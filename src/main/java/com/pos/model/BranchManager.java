package com.pos.model;

/** Manages exactly one branch. */
public class BranchManager extends User {
    private static final long serialVersionUID = 1L;

    public BranchManager() {
        super(Role.BRANCH_MANAGER);
    }
}
