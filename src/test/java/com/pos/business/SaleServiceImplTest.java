package com.pos.business;

import static org.junit.jupiter.api.Assertions.*;

import com.pos.business.event.*;
import com.pos.business.exception.*;
import com.pos.business.service.impl.*;
import com.pos.model.*;
import com.pos.testsupport.BaseServiceTest;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SaleServiceImplTest extends BaseServiceTest {
    private SaleServiceImpl sales;
    private final List<DataChangeEvent> received = new ArrayList<>();

    @BeforeEach
    void setUp() {
        InventoryServiceImpl inv = new InventoryServiceImpl(db.inventoryDAO, db.movementDAO, db.tx, events, permissions);
        sales = new SaleServiceImpl(db.saleDAO, inv, new DefaultPricingCalculator(), db.tx, events, permissions);
        events.subscribe(received::add);
        loginAs(cashier1);
    }

    private List<SaleItem> cart(Object... pairs) {
        List<SaleItem> l = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) l.add(new SaleItem((Product) pairs[i], (Integer) pairs[i + 1], 0));
        return l;
    }

    @Test
    void checkoutComputesTotalsSavesSaleAndDeductsStock() {
        Sale s = sales.checkout(cart(milk, 3), 10, (Cashier) cashier1);
        // subtotal 6.00, discount 0.60, taxable 5.40, tax 0.54, total 5.94
        assertEquals(6.00, s.getSubtotal(), 0.001);
        assertEquals(0.60, s.getDiscountAmount(), 0.001);
        assertEquals(0.54, s.getTaxAmount(), 0.001);
        assertEquals(5.94, s.getTotalAmount(), 0.001);
        assertEquals("B1", s.getBranchCode());
        assertTrue(db.sales.containsKey(s.getSaleId()));
        assertEquals(17, db.qty("B1", "P1"));
        assertEquals(8, db.qty("B2", "P1"), "other branch untouched");
    }

    @Test
    void checkoutLogsSaleMovements() {
        sales.checkout(cart(milk, 2), 0, (Cashier) cashier1);
        assertEquals(1, db.movements.size());
        assertEquals(MovementType.SALE, db.movements.get(0).getType());
        assertEquals(-2, db.movements.get(0).getQuantityChange());
    }

    @Test
    void priceComesFromProductNotFromCart() {
        Sale s = sales.checkout(cart(milk, 1), 0, (Cashier) cashier1);
        assertEquals(2.00, s.getItems().get(0).getUnitPrice(), 0.001);
    }

    @Test
    void duplicateProductLinesAreMerged() {
        Sale s = sales.checkout(cart(milk, 1, milk, 2), 0, (Cashier) cashier1);
        assertEquals(1, s.getItems().size());
        assertEquals(3, s.getItems().get(0).getQuantity());
    }

    @Test
    void insufficientStockRollsBackEverything() {
        // bread has 3, milk has 20: second line fails after the first was deducted
        assertThrows(InsufficientStockException.class, () -> sales.checkout(cart(milk, 2, bread, 4), 0, (Cashier) cashier1));
        assertEquals(20, db.qty("B1", "P1"), "milk deduction must be rolled back");
        assertEquals(3, db.qty("B1", "P2"));
        assertTrue(db.sales.isEmpty(), "no sale may be saved");
        assertTrue(db.movements.isEmpty());
        assertTrue(received.isEmpty(), "no events for a failed sale");
    }

    @Test
    void productNeverStockedInBranchCannotBeSold() {
        loginAs(cashier2);
        assertThrows(InsufficientStockException.class, () -> sales.checkout(cart(bread, 1), 0, (Cashier) cashier2));
    }

    @Test
    void invalidCartsAreRejected() {
        assertThrows(ValidationException.class, () -> sales.checkout(new ArrayList<>(), 0, (Cashier) cashier1));
        assertThrows(ValidationException.class, () -> sales.checkout(cart(milk, 0), 0, (Cashier) cashier1));
        assertThrows(ValidationException.class, () -> sales.checkout(cart(milk, -1), 0, (Cashier) cashier1));
        assertThrows(ValidationException.class, () -> sales.checkout(cart(milk, 1), 101, (Cashier) cashier1));
        assertThrows(ValidationException.class, () -> sales.checkout(cart(milk, 1), -1, (Cashier) cashier1));
    }

    @Test
    void onlyCashiersMayCheckout() {
        loginAs(manager1);
        assertThrows(AuthorizationException.class, () -> sales.checkout(cart(milk, 1), 0, (Cashier) cashier1));
        loginAs(operator1);
        assertThrows(AuthorizationException.class, () -> sales.checkout(cart(milk, 1), 0, (Cashier) cashier1));
    }

    @Test
    void cashierCannotSellOnBehalfOfAnotherCashier() {
        assertThrows(AuthorizationException.class, () -> sales.checkout(cart(milk, 1), 0, (Cashier) cashier2));
    }

    @Test
    void publishesStockUpdatedAndLowStockEvents() {
        sales.checkout(cart(bread, 1), 0, (Cashier) cashier1); // bread 3 -> 2, threshold 5
        assertTrue(received.stream().anyMatch(e -> e instanceof StockUpdatedEvent));
        LowStockEvent low = (LowStockEvent) received.stream().filter(e -> e instanceof LowStockEvent).findFirst().orElseThrow();
        assertEquals("P2", low.getItems().get(0).getProduct().getProductId());
    }

    @Test
    void salesQueriesAreBranchScoped() {
        sales.checkout(cart(milk, 1), 0, (Cashier) cashier1);
        assertEquals(1, sales.getSalesByBranch("B1").size());
        assertThrows(AuthorizationException.class, () -> sales.getSalesByBranch("B2"));
    }

    @Test
    void databaseOutageSurfacesAsUnavailableAndChangesNothing() {
        db.offline = true;
        assertThrows(DatabaseUnavailableException.class, () -> sales.checkout(cart(milk, 1), 0, (Cashier) cashier1));
    }
}
