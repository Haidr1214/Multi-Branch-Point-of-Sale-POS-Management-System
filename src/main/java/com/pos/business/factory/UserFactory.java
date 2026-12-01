package com.pos.business.factory;

import com.pos.model.*;

/** Factory that creates the correct {@link User} subclass for a {@link Role}. */
public final class UserFactory {
    private UserFactory() { }

    /**
     * Creates a user of the given role.
     *
     * @param passwordHash an already hashed password
     * @return a new user (not yet validated or persisted)
     */
    public static User create(Role role, String username, String name, String email, String passwordHash,
                              String branchCode, double salary) {
        User u = switch (role) {
            case SUPER_ADMIN -> new SuperAdmin();
            case BRANCH_MANAGER -> new BranchManager();
            case DATA_ENTRY_OPERATOR -> new DataEntryOperator();
            case CASHIER -> new Cashier();
        };
        u.setUsername(username);
        u.setName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordHash);
        u.setBranchCode(role == Role.SUPER_ADMIN ? null : branchCode);
        u.setSalary(salary);
        return u;
    }
}
