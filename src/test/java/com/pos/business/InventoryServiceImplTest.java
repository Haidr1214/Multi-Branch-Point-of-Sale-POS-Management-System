package com.pos.business;

import static org.junit.jupiter.api.Assertions.*;

import com.pos.business.event.*;
import com.pos.business.exception.*;
import com.pos.business.service.impl.InventoryServiceImpl;
import com.pos.model.*;
import com.pos.testsupport.BaseServiceTest;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InventoryServiceImplTest extends BaseServiceTest {
    private InventoryServiceImpl inv;
    private final List<DataChangeEvent> received = new ArrayList<>();

    @BeforeEach
    void setUp() {
        inv = new InventoryServiceImpl(db.inventoryDAO, db.movementDAO, db.tx, events, permissions);
        events.subscribe(received::add);
        loginAs(operator1);
    }

    @Test
    void restockIncreasesStockAndIsLogged() {
        inv.adjustStock("B1", "P1", 10, MovementType.RESTOCK);
        assertEquals(30, inv.getStock("B1", "P1"));
        assertEquals(1, inv.getMovements("B1").size());
        assertEquals("op1", inv.getMovements("B1").get(0).getPerformedBy());
        assertTrue(received.stream().anyMatch(e -> e instanceof StockUpdatedEvent));
    }

    @Test
    void restockCreatesRowForProductNotYetStocked() {
        db.addProduct("P3", "Juice", db.categories.values().iterator().next(), 1, 2);
        inv.adjustStock("B1", "P3", 5, MovementType.RESTOCK);
        assertEquals(5, db.qty("B1", "P3"));
    }

    @Test
    void adjustmentCanRemoveStockButNotBelowZero() {
        inv.adjustStock("B1", "P1", -5, MovementType.ADJUSTMENT);
        assertEquals(15, db.qty("B1", "P1"));
        assertThrows(ValidationException.class, () -> inv.adjustStock("B1", "P1", -16, MovementType.ADJUSTMENT));
        assertEquals(15, db.qty("B1", "P1"));
    }

    @Test
    void invalidManualChangesAreRejected() {
        assertThrows(ValidationException.class, () -> inv.adjustStock("B1", "P1", 0, MovementType.RESTOCK));
        assertThrows(ValidationException.class, () -> inv.adjustStock("B1", "P1", -1, MovementType.RESTOCK));
        assertThrows(ValidationException.class, () -> inv.adjustStock("B1", "P1", 5, MovementType.SALE));
        assertThrows(ValidationException.class, () -> inv.adjustStock("B1", "P1", 5, null));
    }

    @Test
    void operatorCannotTouchAnotherBranch() {
        assertThrows(AuthorizationException.class, () -> inv.adjustStock("B2", "P1", 5, MovementType.RESTOCK));
        assertThrows(AuthorizationException.class, () -> inv.getInventory("B2"));
    }

    @Test
    void cashierAndManagerCannotAdjustStock() {
        loginAs(cashier1);
        assertThrows(AuthorizationException.class, () -> inv.adjustStock("B1", "P1", 5, MovementType.RESTOCK));
        loginAs(manager1);
        assertThrows(AuthorizationException.class, () -> inv.adjustStock("B1", "P1", 5, MovementType.RESTOCK));
    }

    @Test
    void adminCanReadAnyBranch() {
        loginAs(admin);
        assertEquals(8, inv.getStock("B2", "P1"));
    }

    @Test
    void lowStockListUsesThreshold() {
        List<BranchInventory> low = inv.getLowStock("B1");
        assertEquals(1, low.size());
        assertEquals("P2", low.get(0).getProduct().getProductId());
        assertTrue(low.get(0).isLowStock());
    }

    @Test
    void removingStockBelowThresholdPublishesLowStockEvent() {
        inv.adjustStock("B1", "P1", -16, MovementType.ADJUSTMENT); // 20 -> 4, threshold 5
        assertTrue(received.stream().anyMatch(e -> e instanceof LowStockEvent));
    }
}
