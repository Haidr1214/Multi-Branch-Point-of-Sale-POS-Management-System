package com.pos.model;

import static org.junit.jupiter.api.Assertions.*;

import com.pos.business.factory.UserFactory;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class ModelTest {
    private final Category cat = new Category(1, "Dairy");

    @Test
    void userValidationRules() {
        User ok = UserFactory.create(Role.CASHIER, "user1", "Name", "a@b.com", "h", "B1", 10);
        assertDoesNotThrow(ok::validate);
        assertThrows(IllegalArgumentException.class, () -> UserFactory.create(Role.CASHIER, "", "N", "a@b.com", "h", "B1", 1).validate());
        assertThrows(IllegalArgumentException.class, () -> UserFactory.create(Role.CASHIER, "u", "N", "bad", "h", "B1", 1).validate());
        assertThrows(IllegalArgumentException.class, () -> UserFactory.create(Role.CASHIER, "u", "N", "a@b.com", "h", " ", 1).validate());
        assertThrows(IllegalArgumentException.class, () -> UserFactory.create(Role.CASHIER, "u", "N", "a@b.com", "h", "B1", -1).validate());
        assertDoesNotThrow(() -> UserFactory.create(Role.SUPER_ADMIN, "root", "R", "r@b.com", "h", null, 0).validate());
    }

    @Test
    void productProfitMargin() {
        assertEquals(50.0, new Product("P", "x", cat, 2, 3, 3, 30).getProfitMargin(), 0.001);
        assertEquals(0.0, new Product("P", "x", cat, 0, 3, 3, 30).getProfitMargin(), 0.001);
    }

    @Test
    void branchInventoryStatus() {
        Product p = new Product("P", "x", cat, 2, 3, 3, 30);
        BranchInventory out = new BranchInventory("B1", p, 0, 5);
        BranchInventory low = new BranchInventory("B1", p, 5, 5);
        BranchInventory ok = new BranchInventory("B1", p, 6, 5);
        assertFalse(out.isInStock());
        assertTrue(out.isLowStock());
        assertTrue(low.isInStock() && low.isLowStock());
        assertFalse(ok.isLowStock());
        assertEquals(12.0, ok.getStockValue(), 0.001);
    }

    @Test
    void branchHelpers() {
        Branch b = new Branch("B1", "Main", "Lahore", "12 Mall Rd", "1");
        assertEquals("12 Mall Rd, Lahore", b.getFullAddress());
        b.setAddress(" ");
        assertEquals("Lahore", b.getFullAddress());
        b.deactivate();
        assertFalse(b.isOperational());
        b.activate();
        assertTrue(b.isOperational());
    }

    @Test
    void saleAndVendorHelpers() {
        Product p = new Product("P", "x", cat, 2, 3, 3, 30);
        Sale s = new Sale();
        s.getItems().add(new SaleItem(p, 2, 3.0));
        s.getItems().add(new SaleItem(p, 1, 3.0));
        assertEquals(3, s.getTotalQuantity());
        assertEquals(2, s.getItemCount());
        assertEquals(6.0, s.getItems().get(0).getLineTotal(), 0.001);
        Vendor v = new Vendor("V", "n", "c");
        assertFalse(v.hasProducts());
        v.addProduct(p);
        v.addProduct(p);
        assertEquals(1, v.getProducts().size());
        v.removeProduct(p);
        assertFalse(v.hasProducts());
    }

    @Test
    void reportAggregations() {
        Report r = new Report();
        r.getSales().add(sale("B1", LocalDate.of(2026, 1, 1), 10));
        r.getSales().add(sale("B1", LocalDate.of(2026, 1, 1), 5));
        r.getSales().add(sale("B2", LocalDate.of(2026, 1, 2), 7));
        assertEquals(15.0, r.getRevenueByBranch().get("B1"), 0.001);
        assertEquals(7.0, r.getRevenueByBranch().get("B2"), 0.001);
        assertEquals(2, r.getRevenueByDay().size());
        assertTrue(r.hasData());
        assertFalse(new Report().hasData());
    }

    private Sale sale(String branch, LocalDate d, double total) {
        Sale s = new Sale();
        s.setBranchCode(branch);
        s.setSaleDate(LocalDateTime.of(d, java.time.LocalTime.NOON));
        s.setTotalAmount(total);
        return s;
    }
}
