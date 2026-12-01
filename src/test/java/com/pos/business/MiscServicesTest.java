package com.pos.business;

import static org.junit.jupiter.api.Assertions.*;

import com.pos.business.event.*;
import com.pos.business.exception.*;
import com.pos.business.factory.UserFactory;
import com.pos.business.security.*;
import com.pos.business.service.impl.*;
import com.pos.model.*;
import com.pos.testsupport.BaseServiceTest;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MiscServicesTest extends BaseServiceTest {

    // ---- branches ----
    @Test
    void branchLifecycle() {
        BranchServiceImpl svc = new BranchServiceImpl(db.branchDAO, db.userDAO, permissions);
        loginAs(admin);
        svc.createBranch(new Branch("b3", "Third", "City", null, "0300-1234567"));
        assertNotNull(db.branches.get("B3"), "codes are stored upper case");
        assertThrows(ValidationException.class, () -> svc.createBranch(new Branch("B3", "Dup", "City", null, null)));
        assertThrows(ValidationException.class, () -> svc.createBranch(new Branch("x", "Bad code", "City", null, null)));
        assertThrows(ValidationException.class, () -> svc.createBranch(new Branch("B4", " ", "City", null, null)));
        svc.deactivateBranch("B3");
        assertFalse(svc.getBranch("B3").isActive());
        svc.activateBranch("B3");
        assertTrue(svc.getBranch("B3").isActive());
    }

    @Test
    void employeeCountIsDerivedFromUsers() {
        BranchServiceImpl svc = new BranchServiceImpl(db.branchDAO, db.userDAO, permissions);
        loginAs(admin);
        assertEquals(3, svc.getBranch("B1").getEmployeeCount()); // manager + cashier + operator
        assertEquals(2, svc.getBranch("B2").getEmployeeCount());
        db.addUser(Role.CASHIER, "extra", "secret12", "B2");
        assertEquals(3, svc.getBranch("B2").getEmployeeCount());
    }

    @Test
    void onlySuperAdminManagesBranches() {
        BranchServiceImpl svc = new BranchServiceImpl(db.branchDAO, db.userDAO, permissions);
        loginAs(manager1);
        assertThrows(AuthorizationException.class, () -> svc.createBranch(new Branch("B9", "N", "C", null, null)));
        assertThrows(AuthorizationException.class, () -> svc.deactivateBranch("B1"));
        assertEquals(2, svc.listBranches().size(), "reading the list is allowed");
    }

    @Test
    void assignManagerRules() {
        BranchServiceImpl svc = new BranchServiceImpl(db.branchDAO, db.userDAO, permissions);
        loginAs(admin);
        db.addBranch("B3");
        svc.assignManager("B3", "mgr1");
        assertEquals("B3", db.users.get("mgr1").getBranchCode());
        assertThrows(ValidationException.class, () -> svc.assignManager("B2", "mgr1"), "B2 already has mgr2");
        assertThrows(ValidationException.class, () -> svc.assignManager("B3", "cash1"), "not a manager");
        assertThrows(ValidationException.class, () -> svc.assignManager("NOPE", "mgr1"));
    }

    // ---- vendors ----
    @Test
    void vendorsAndProductLinks() {
        VendorServiceImpl svc = new VendorServiceImpl(db.vendorDAO, db.productDAO, permissions);
        loginAs(operator1);
        svc.addVendor(new Vendor("V1", "Acme", "acme@x.com"));
        assertThrows(ValidationException.class, () -> svc.addVendor(new Vendor("V1", "Dup", "")));
        assertThrows(ValidationException.class, () -> svc.addVendor(new Vendor("V2", "", "")));
        svc.linkProduct("V1", "P1");
        assertEquals(1, svc.getVendor("V1").getProducts().size());
        assertThrows(ValidationException.class, () -> svc.linkProduct("V1", "P1"));
        assertThrows(ValidationException.class, () -> svc.linkProduct("V1", "NOPE"));
        svc.unlinkProduct("V1", "P1");
        assertTrue(svc.getVendor("V1").getProducts().isEmpty());
        svc.deleteVendor("V1");
        assertNull(db.vendors.get("V1"));
    }

    @Test
    void vendorAccessIsLimitedToManagersAndOperators() {
        VendorServiceImpl svc = new VendorServiceImpl(db.vendorDAO, db.productDAO, permissions);
        loginAs(manager1);
        assertDoesNotThrow(svc::listVendors);
        loginAs(cashier1);
        assertThrows(AuthorizationException.class, svc::listVendors);
        loginAs(admin);
        assertThrows(AuthorizationException.class, svc::listVendors);
    }

    // ---- receipt ----
    @Test
    void receiptShowsLinesTotalsAndCashier() {
        Sale s = new Sale();
        s.setSaleId("S-1");
        s.setBranchCode("B1");
        s.setCashier((Cashier) cashier1);
        s.setSaleDate(java.time.LocalDateTime.of(2026, 11, 20, 10, 30, 0));
        s.getItems().add(new SaleItem(milk, 3, 2.0));
        s.setSubtotal(6);
        s.setDiscountPercent(10);
        s.setDiscountAmount(0.6);
        s.setTaxAmount(0.54);
        s.setTotalAmount(5.94);
        String r = new ReceiptServiceImpl().generateReceipt(s);
        assertTrue(r.contains("S-1"));
        assertTrue(r.contains("Milk"));
        assertTrue(r.contains("$5.94"));
        assertTrue(r.contains("Discount (10%)"));
        assertTrue(r.contains("cash1 name"));
    }

    @Test
    void receiptUsesConfiguredCurrency() {
        AppConfig.getInstance().apply(new AppSettings(10, 0.1, "Rs "));
        Sale s = new Sale();
        s.setSaleId("S-2");
        s.setBranchCode("B1");
        s.setCashier((Cashier) cashier1);
        s.setSaleDate(java.time.LocalDateTime.now());
        s.setTotalAmount(10);
        assertTrue(new ReceiptServiceImpl().generateReceipt(s).contains("Rs 10.00"));
    }

    // ---- events (observer) ----
    @Test
    void observersAreNotifiedAndCanUnsubscribe() {
        EventPublisher p = new EventPublisher();
        List<DataChangeEvent> got = new ArrayList<>();
        DataChangeListener l = got::add;
        p.subscribe(l);
        p.subscribe(l);
        assertEquals(1, p.listenerCount(), "no duplicate subscription");
        p.publish(new StockUpdatedEvent("B1"));
        assertEquals(1, got.size());
        p.unsubscribe(l);
        p.publish(new StockUpdatedEvent("B1"));
        assertEquals(1, got.size());
    }

    @Test
    void failingObserverDoesNotBlockOthers() {
        EventPublisher p = new EventPublisher();
        List<DataChangeEvent> got = new ArrayList<>();
        p.subscribe(e -> { throw new IllegalStateException("boom"); });
        p.subscribe(got::add);
        p.publish(new SyncStatusChangedEvent(2));
        assertEquals(1, got.size());
    }

    // ---- factory / hasher / settings ----
    @Test
    void userFactoryCreatesTheRightSubclass() {
        assertInstanceOf(SuperAdmin.class, UserFactory.create(Role.SUPER_ADMIN, "a", "A", "a@x.com", "h", "B1", 0));
        assertNull(UserFactory.create(Role.SUPER_ADMIN, "a", "A", "a@x.com", "h", "B1", 0).getBranchCode());
        assertInstanceOf(BranchManager.class, UserFactory.create(Role.BRANCH_MANAGER, "a", "A", "a@x.com", "h", "B1", 0));
        assertInstanceOf(Cashier.class, UserFactory.create(Role.CASHIER, "a", "A", "a@x.com", "h", "B1", 0));
        assertInstanceOf(DataEntryOperator.class, UserFactory.create(Role.DATA_ENTRY_OPERATOR, "a", "A", "a@x.com", "h", "B1", 0));
    }

    @Test
    void passwordHasherSaltsAndVerifies() {
        PasswordHasher h = new PasswordHasher();
        String a = h.hash("secret"), b = h.hash("secret");
        assertNotEquals(a, b, "salted");
        assertTrue(h.verify("secret", a));
        assertFalse(h.verify("other", a));
        assertFalse(h.verify("secret", "not-a-hash"));
        assertFalse(h.verify(null, a));
    }

    @Test
    void appConfigAppliesAndExportsSettings() {
        AppConfig c = AppConfig.getInstance();
        c.apply(new AppSettings(3, 0.2, "EUR "));
        assertEquals(0.2, c.getTaxRate(), 0.0001);
        assertEquals("EUR 1.50", c.format(1.5));
        assertEquals(3, c.toSettings().getLowStockThreshold());
        c.reset();
        assertEquals("$", c.getCurrencySymbol());
    }
}
