package com.pos.model;

/**
 * The four user roles of the system. Each role maps to a fixed set of
 * {@link Permission}s (see {@code PermissionService}).
 */
public enum Role {
    SUPER_ADMIN("Super Admin"),
    BRANCH_MANAGER("Branch Manager"),
    DATA_ENTRY_OPERATOR("Data Entry Operator"),
    CASHIER("Cashier");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    /** @return human readable role name used in the UI */
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
