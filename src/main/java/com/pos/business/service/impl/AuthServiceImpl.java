package com.pos.business.service.impl;

import com.pos.business.exception.AuthenticationException;
import com.pos.business.security.PasswordHasher;
import com.pos.business.security.PermissionService;
import com.pos.business.security.SessionManager;
import com.pos.business.service.AuthService;
import com.pos.data.dao.BranchDAO;
import com.pos.data.dao.UserDAO;
import com.pos.model.Branch;
import com.pos.model.Role;
import com.pos.model.User;

/** Default {@link AuthService}: BCrypt password check plus role and branch status checks. */
public class AuthServiceImpl extends AbstractService implements AuthService {
    private final UserDAO userDAO;
    private final BranchDAO branchDAO;
    private final PasswordHasher hasher;
    private final SessionManager session;

    public AuthServiceImpl(UserDAO userDAO, BranchDAO branchDAO, PasswordHasher hasher,
                           SessionManager session, PermissionService permissions) {
        super(permissions);
        this.userDAO = userDAO;
        this.branchDAO = branchDAO;
        this.hasher = hasher;
        this.session = session;
    }

    @Override
    public User login(String username, String password, Role role) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new AuthenticationException("Enter your username and password");
        }
        User user = guard(() -> userDAO.findByUsername(username.trim()));
        if (user == null || user.getRole() != role || !hasher.verify(password, user.getPasswordHash())) {
            throw new AuthenticationException("Invalid username or password for " + role.getDisplayName());
        }
        if (role != Role.SUPER_ADMIN) {
            Branch b = guard(() -> branchDAO.findById(user.getBranchCode()));
            if (b == null || !b.isOperational()) {
                throw new AuthenticationException("Your branch is deactivated. Contact the administrator.");
            }
        }
        session.setCurrentUser(user);
        return user;
    }

    @Override
    public void logout() {
        session.clear();
    }

    @Override
    public User getCurrentUser() {
        return session.getCurrentUser();
    }
}
