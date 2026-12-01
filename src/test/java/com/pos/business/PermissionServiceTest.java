package com.pos.business;

import static org.junit.jupiter.api.Assertions.*;

import com.pos.business.exception.AuthorizationException;
import com.pos.business.security.RoleBasedPermissionService;
import com.pos.model.*;
import org.junit.jupiter.api.Test;

class PermissionServiceTest {
    private final RoleBasedPermissionService ps = new RoleBasedPermissionService();

    private User user(Role r) {
        return com.pos.business.factory.UserFactory.create(r, "u", "U", "u@x.com", "h", r == Role.SUPER_ADMIN ? null : "B1", 0);
    }

    @Test
    void superAdminManagesBranchesAndSeesAllReports() {
        User u = user(Role.SUPER_ADMIN);
        assertTrue(ps.hasPermission(u, Permission.MANAGE_BRANCHES));
        assertTrue(ps.hasPermission(u, Permission.VIEW_ALL_REPORTS));
        assertFalse(ps.hasPermission(u, Permission.PROCESS_SALE));
        assertFalse(ps.hasPermission(u, Permission.MANAGE_PRODUCTS));
    }

    @Test
    void branchManagerManagesStaffAndVendorsButNotBranches() {
        User u = user(Role.BRANCH_MANAGER);
        assertTrue(ps.hasPermission(u, Permission.MANAGE_STAFF));
        assertTrue(ps.hasPermission(u, Permission.MANAGE_VENDORS));
        assertTrue(ps.hasPermission(u, Permission.VIEW_BRANCH_REPORTS));
        assertFalse(ps.hasPermission(u, Permission.MANAGE_BRANCHES));
        assertFalse(ps.hasPermission(u, Permission.VIEW_ALL_REPORTS));
    }

    @Test
    void dataEntryOperatorManagesProductsAndVendorsOnly() {
        User u = user(Role.DATA_ENTRY_OPERATOR);
        assertTrue(ps.hasPermission(u, Permission.MANAGE_PRODUCTS));
        assertTrue(ps.hasPermission(u, Permission.MANAGE_VENDORS));
        assertFalse(ps.hasPermission(u, Permission.PROCESS_SALE));
        assertFalse(ps.hasPermission(u, Permission.MANAGE_STAFF));
    }

    @Test
    void cashierOnlyProcessesSales() {
        User u = user(Role.CASHIER);
        assertTrue(ps.hasPermission(u, Permission.PROCESS_SALE));
        for (Permission p : Permission.values()) {
            if (p != Permission.PROCESS_SALE) assertFalse(ps.hasPermission(u, p), p.name());
        }
    }

    @Test
    void requireThrowsForMissingPermissionAndForNoUser() {
        assertThrows(AuthorizationException.class, () -> ps.requirePermission(user(Role.CASHIER), Permission.MANAGE_BRANCHES));
        assertThrows(AuthorizationException.class, () -> ps.requirePermission(null, Permission.PROCESS_SALE));
        assertFalse(ps.hasPermission(null, Permission.PROCESS_SALE));
    }
}
