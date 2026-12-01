package com.pos.model;

/** Processes sales in one branch. */
public class Cashier extends User {
    private static final long serialVersionUID = 1L;

    public Cashier() {
        super(Role.CASHIER);
    }
}
