package com.pos.business;

import static org.junit.jupiter.api.Assertions.*;

import com.pos.business.exception.AuthorizationException;
import com.pos.business.exception.ValidationException;
import com.pos.business.security.PasswordHasher;
import com.pos.business.service.impl.UserServiceImpl;
import com.pos.model.Role;
import com.pos.model.User;
import com.pos.testsupport.BaseServiceTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UserServiceImplTest extends BaseServiceTest {
    private UserServiceImpl users;

    @BeforeEach
    void setUp() {
        users = new UserServiceImpl(db.userDAO, db.branchDAO, new PasswordHasher(), permissions);
    }

    @Test
    void adminCreatesManagerForEmptyBranch() {
        db.users.remove("mgr2");
        loginAs(admin);
        User u = users.createUser(Role.BRANCH_MANAGER, "newmgr", "New Manager", "n@x.com", "secret1", "B2", 5000);
        assertEquals("B2", u.getBranchCode());
        assertTrue(db.users.containsKey("newmgr"));
        assertNotEquals("secret1", db.users.get("newmgr").getPasswordHash());
    }

    @Test
    void branchCannotHaveTwoManagers() {
        loginAs(admin);
        assertThrows(ValidationException.class,
                () -> users.createUser(Role.BRANCH_MANAGER, "second", "Second", "s@x.com", "secret1", "B1", 1));
    }

    @Test
    void managerCreatesStaffInOwnBranchEvenIfAnotherBranchIsRequested() {
        loginAs(manager1);
        User u = users.createUser(Role.CASHIER, "newcash", "New Cashier", "c@x.com", "secret1", "B2", 100);
        assertEquals("B1", u.getBranchCode());
    }

    @Test
    void managerCannotCreateManagerOrAdmin() {
        loginAs(manager1);
        assertThrows(AuthorizationException.class, () -> users.createUser(Role.BRANCH_MANAGER, "m", "M", "m@x.com", "secret1", "B1", 1));
        assertThrows(ValidationException.class, () -> users.createUser(Role.SUPER_ADMIN, "a", "A", "a@x.com", "secret1", null, 1));
    }

    @Test
    void cashierAndOperatorCannotManageUsers() {
        loginAs(cashier1);
        assertThrows(AuthorizationException.class, () -> users.createUser(Role.CASHIER, "x1", "X", "x@x.com", "secret1", "B1", 1));
        loginAs(operator1);
        assertThrows(AuthorizationException.class, () -> users.listByBranch("B1", null));
    }

    @Test
    void validationRules() {
        loginAs(manager1);
        assertThrows(ValidationException.class, () -> users.createUser(Role.CASHIER, "ab", "N", "n@x.com", "secret1", "B1", 1));      // short username
        assertThrows(ValidationException.class, () -> users.createUser(Role.CASHIER, "okname", "N", "n@x.com", "123", "B1", 1));        // short password
        assertThrows(ValidationException.class, () -> users.createUser(Role.CASHIER, "okname", "N", "not-an-email", "secret1", "B1", 1));
        assertThrows(ValidationException.class, () -> users.createUser(Role.CASHIER, "okname", "N", "n@x.com", "secret1", "B1", -5));
        assertThrows(ValidationException.class, () -> users.createUser(Role.CASHIER, "cash1", "Dup", "d@x.com", "secret1", "B1", 1));    // duplicate
    }

    @Test
    void managerCannotTouchOtherBranchOrManagers() {
        loginAs(manager1);
        assertThrows(AuthorizationException.class, () -> users.deleteUser("cash2"));
        assertThrows(AuthorizationException.class, () -> users.changePassword("cash2", "newsecret"));
        assertThrows(AuthorizationException.class, () -> users.listByBranch("B2", null));
        assertThrows(AuthorizationException.class, () -> users.deleteUser("mgr2"));
    }

    @Test
    void passwordChangeStoresNewHash() {
        loginAs(manager1);
        String old = cashier1.getPasswordHash();
        users.changePassword("cash1", "brandnew1");
        assertNotEquals(old, db.users.get("cash1").getPasswordHash());
        assertTrue(new PasswordHasher().verify("brandnew1", db.users.get("cash1").getPasswordHash()));
    }

    @Test
    void cannotDeleteYourselfAndAdminIsProtected() {
        loginAs(admin);
        assertThrows(ValidationException.class, () -> users.deleteUser("admin"));
        loginAs(manager1);
        users.deleteUser("cash1");
        assertFalse(db.users.containsKey("cash1"));
    }

    @Test
    void listByBranchFiltersByRole() {
        loginAs(manager1);
        assertEquals(1, users.listByBranch("B1", Role.CASHIER).size());
        assertEquals(3, users.listByBranch("B1", null).size());
    }

    @Test
    void notLoggedInIsRejected() {
        assertThrows(com.pos.business.exception.AuthenticationException.class, () -> users.listAll());
    }
}
