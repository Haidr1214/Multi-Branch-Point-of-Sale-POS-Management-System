package com.pos.business.security;

import com.pos.model.Permission;
import com.pos.model.User;

/** Decides what a user may do. Role checks live in the business layer, not only in the UI (NFR-5). */
public interface PermissionService {
    boolean hasPermission(User u, Permission p);

    /** @throws com.pos.business.exception.AuthorizationException if the user lacks the permission */
    void requirePermission(User u, Permission p);
}
