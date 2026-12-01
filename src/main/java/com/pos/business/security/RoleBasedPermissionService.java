package com.pos.business.security;

import com.pos.business.exception.AuthorizationException;
import com.pos.model.Permission;
import com.pos.model.Role;
import com.pos.model.User;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** {@link PermissionService} that maps each {@link Role} to a fixed set of {@link Permission}s. */
public class RoleBasedPermissionService implements PermissionService {
    private static final Map<Role, Set<Permission>> GRANTS = new EnumMap<>(Role.class);

    static {
        GRANTS.put(Role.SUPER_ADMIN, EnumSet.of(Permission.MANAGE_BRANCHES, Permission.MANAGE_STAFF,
                Permission.VIEW_ALL_REPORTS, Permission.VIEW_BRANCH_REPORTS));
        GRANTS.put(Role.BRANCH_MANAGER, EnumSet.of(Permission.MANAGE_STAFF, Permission.MANAGE_VENDORS,
                Permission.VIEW_BRANCH_REPORTS));
        GRANTS.put(Role.DATA_ENTRY_OPERATOR, EnumSet.of(Permission.MANAGE_PRODUCTS, Permission.MANAGE_VENDORS));
        GRANTS.put(Role.CASHIER, EnumSet.of(Permission.PROCESS_SALE));
    }

    @Override
    public boolean hasPermission(User u, Permission p) {
        return u != null && u.getRole() != null && GRANTS.get(u.getRole()).contains(p);
    }

    @Override
    public void requirePermission(User u, Permission p) {
        if (u == null) {
            throw new AuthorizationException("You must be logged in");
        }
        if (!hasPermission(u, p)) {
            throw new AuthorizationException(u.getRole().getDisplayName() + " is not allowed to perform this action ("
                    + p + ")");
        }
    }
}
