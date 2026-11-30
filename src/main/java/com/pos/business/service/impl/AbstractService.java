package com.pos.business.service.impl;

import com.pos.business.exception.AuthenticationException;
import com.pos.business.exception.AuthorizationException;
import com.pos.business.exception.DatabaseUnavailableException;
import com.pos.business.exception.ServiceException;
import com.pos.business.security.PermissionService;
import com.pos.business.security.SessionManager;
import com.pos.data.dao.DataAccessException;
import com.pos.model.Permission;
import com.pos.model.Role;
import com.pos.model.User;
import java.util.function.Supplier;

/** Shared helpers of the service implementations: current user, permission checks, error translation. */
abstract class AbstractService {
    protected final PermissionService permissions;

    protected AbstractService(PermissionService permissions) {
        this.permissions = permissions;
    }

    /** @return the logged-in user @throws AuthenticationException if nobody is logged in */
    protected User currentUser() {
        User u = SessionManager.getInstance().getCurrentUser();
        if (u == null) throw new AuthenticationException("You must be logged in");
        return u;
    }

    protected User require(Permission p) {
        User u = currentUser();
        permissions.requirePermission(u, p);
        return u;
    }

    /** Requires at least one of the permissions. */
    protected User requireAny(Permission... any) {
        User u = currentUser();
        for (Permission p : any) {
            if (permissions.hasPermission(u, p)) return u;
        }
        permissions.requirePermission(u, any[0]); // throws with a useful message
        return u;
    }

    /** Super Admin may touch every branch; everybody else only their own. */
    protected void requireBranchAccess(String branchCode) {
        User u = currentUser();
        if (u.getRole() == Role.SUPER_ADMIN) return;
        if (branchCode == null || !branchCode.equals(u.getBranchCode())) {
            throw new AuthorizationException("You can only access data of your own branch");
        }
    }

    protected static ServiceException translate(DataAccessException e) {
        if (e.isConnectivityFailure()) {
            return new DatabaseUnavailableException("The database is not reachable. Check that MySQL is running.", e);
        }
        return new ServiceException(e.getMessage(), e);
    }

    /** Runs data-layer work and converts {@link DataAccessException} into {@link ServiceException}s. */
    protected <T> T guard(Supplier<T> work) {
        try {
            return work.get();
        } catch (DataAccessException e) {
            throw translate(e);
        }
    }

    protected void guardRun(Runnable work) {
        guard(() -> { work.run(); return null; });
    }

    protected static String requireText(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new com.pos.business.exception.ValidationException(label + " is required");
        }
        return value.trim();
    }

    protected static void requireNonNegative(double value, String label) {
        if (value < 0 || Double.isNaN(value)) {
            throw new com.pos.business.exception.ValidationException(label + " cannot be negative");
        }
    }
}
