package com.pos.model;

/** Fine grained permissions checked by the business layer. */
public enum Permission {
    MANAGE_BRANCHES,
    MANAGE_STAFF,
    MANAGE_PRODUCTS,
    MANAGE_VENDORS,
    PROCESS_SALE,
    VIEW_BRANCH_REPORTS,
    VIEW_ALL_REPORTS
}
