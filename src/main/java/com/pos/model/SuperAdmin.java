package com.pos.model;

/** The system-wide administrator; has no branch (branch code is null). */
public class SuperAdmin extends User {
    private static final long serialVersionUID = 1L;

    public SuperAdmin() {
        super(Role.SUPER_ADMIN);
    }
}
