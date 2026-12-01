package com.pos.data.dao;

import com.pos.model.Role;
import com.pos.model.User;
import java.util.List;

/** Persistence operations for {@link User}s (table {@code app_user}). */
public interface UserDAO extends GenericDAO<User, String> {
    User findByUsername(String username);
    List<User> findByBranch(String branchCode);
    int countByBranch(String branchCode);
    User findByBranchAndRole(String branchCode, Role role);
    boolean exists(String username);
}
