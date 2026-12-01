package com.pos.testsupport;

import com.pos.business.event.EventPublisher;
import com.pos.business.security.*;
import com.pos.model.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

/** Common fixture: two branches, one user per role, a few products with stock, and a clean session. */
public abstract class BaseServiceTest {
    protected FakeDb db;
    protected PermissionService permissions = new RoleBasedPermissionService();
    protected EventPublisher events;
    protected User admin, manager1, manager2, cashier1, operator1, cashier2;
    protected Product milk, bread;

    @BeforeEach
    void baseSetUp() {
        db = new FakeDb();
        events = new EventPublisher();
        AppConfig.getInstance().reset();
        db.addBranch("B1");
        db.addBranch("B2");
        admin = db.addUser(Role.SUPER_ADMIN, "admin", "admin123", null);
        manager1 = db.addUser(Role.BRANCH_MANAGER, "mgr1", "manager1", "B1");
        manager2 = db.addUser(Role.BRANCH_MANAGER, "mgr2", "manager2", "B2");
        cashier1 = db.addUser(Role.CASHIER, "cash1", "cashier1", "B1");
        cashier2 = db.addUser(Role.CASHIER, "cash2", "cashier2", "B2");
        operator1 = db.addUser(Role.DATA_ENTRY_OPERATOR, "op1", "operator1", "B1");
        Category dairy = db.addCategory("Dairy");
        milk = db.addProduct("P1", "Milk", dairy, 1.0, 2.0);
        bread = db.addProduct("P2", "Bread", dairy, 0.5, 1.0);
        db.setStock("B1", "P1", 20, 5);
        db.setStock("B1", "P2", 3, 5);
        db.setStock("B2", "P1", 8, 5);
        SessionManager.getInstance().clear();
    }

    @AfterEach
    void baseTearDown() {
        SessionManager.getInstance().clear();
        AppConfig.getInstance().reset();
    }

    protected void loginAs(User u) {
        SessionManager.getInstance().setCurrentUser(u);
    }
}
