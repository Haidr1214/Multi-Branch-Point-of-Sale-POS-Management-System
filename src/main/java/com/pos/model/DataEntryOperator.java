package com.pos.model;

/** Maintains products, vendors and stock of one branch. */
public class DataEntryOperator extends User {
    private static final long serialVersionUID = 1L;

    public DataEntryOperator() {
        super(Role.DATA_ENTRY_OPERATOR);
    }
}
