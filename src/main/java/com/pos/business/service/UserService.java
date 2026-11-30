package com.pos.business.service;

import com.pos.model.Role;
import com.pos.model.User;
import java.util.List;

/** Staff and account management. Branch Managers are limited to Cashiers and Data Entry Operators of their branch. */
public interface UserService {
    /**
     * Creates a user. The password is hashed here; callers pass the raw password.
     *
     * @return the created user
     */
    User createUser(Role role, String username, String name, String email, String rawPassword,
                    String branchCode, double salary);

    /** Updates name, email and salary of an existing user. */
    void updateUser(User u);

    void changePassword(String username, String newPassword);
    void deleteUser(String username);

    /** @param role role filter, or null for all roles */
    List<User> listByBranch(String branchCode, Role role);

    /** @return all users of all branches (Super Admin only) */
    List<User> listAll();
}
