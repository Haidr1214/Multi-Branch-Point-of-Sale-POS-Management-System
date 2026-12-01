package com.pos.business;

import static org.junit.jupiter.api.Assertions.*;

import com.pos.business.exception.AuthenticationException;
import com.pos.business.exception.DatabaseUnavailableException;
import com.pos.business.security.PasswordHasher;
import com.pos.business.security.SessionManager;
import com.pos.business.service.impl.AuthServiceImpl;
import com.pos.model.Role;
import com.pos.testsupport.BaseServiceTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthServiceImplTest extends BaseServiceTest {
    private AuthServiceImpl auth;

    @BeforeEach
    void setUp() {
        auth = new AuthServiceImpl(db.userDAO, db.branchDAO, new PasswordHasher(), SessionManager.getInstance(), permissions);
    }

    @Test
    void validLoginStartsSession() {
        assertEquals("cash1", auth.login("cash1", "cashier1", Role.CASHIER).getUsername());
        assertEquals("cash1", auth.getCurrentUser().getUsername());
    }

    @Test
    void logoutClearsSession() {
        auth.login("cash1", "cashier1", Role.CASHIER);
        auth.logout();
        assertNull(auth.getCurrentUser());
    }

    @Test
    void wrongPasswordIsRejected() {
        assertThrows(AuthenticationException.class, () -> auth.login("cash1", "nope", Role.CASHIER));
        assertNull(auth.getCurrentUser());
    }

    @Test
    void unknownUserIsRejectedWithSameMessage() {
        AuthenticationException a = assertThrows(AuthenticationException.class, () -> auth.login("ghost", "x", Role.CASHIER));
        AuthenticationException b = assertThrows(AuthenticationException.class, () -> auth.login("cash1", "bad", Role.CASHIER));
        assertEquals(a.getMessage(), b.getMessage());
    }

    @Test
    void rightPasswordWrongRoleIsRejected() {
        assertThrows(AuthenticationException.class, () -> auth.login("cash1", "cashier1", Role.BRANCH_MANAGER));
    }

    @Test
    void blankInputIsRejected() {
        assertThrows(AuthenticationException.class, () -> auth.login("", "", Role.CASHIER));
        assertThrows(AuthenticationException.class, () -> auth.login(null, null, Role.CASHIER));
    }

    @Test
    void usersOfDeactivatedBranchCannotLogIn() {
        db.branches.get("B1").deactivate();
        assertThrows(AuthenticationException.class, () -> auth.login("cash1", "cashier1", Role.CASHIER));
        assertDoesNotThrow(() -> auth.login("admin", "admin123", Role.SUPER_ADMIN));
    }

    @Test
    void databaseOutageIsReportedAsUnavailable() {
        db.offline = true;
        assertThrows(DatabaseUnavailableException.class, () -> auth.login("cash1", "cashier1", Role.CASHIER));
    }

    @Test
    void storedPasswordsAreHashedNotPlain() {
        assertNotEquals("cashier1", cashier1.getPasswordHash());
        assertTrue(cashier1.getPasswordHash().startsWith("$2"));
    }
}
