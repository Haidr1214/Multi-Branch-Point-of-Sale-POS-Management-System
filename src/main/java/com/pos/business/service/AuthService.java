package com.pos.business.service;

import com.pos.model.Role;
import com.pos.model.User;

/** Login, logout and access to the current session user. */
public interface AuthService {
    /**
     * Authenticates a user for the chosen role and starts a session.
     *
     * @throws com.pos.business.exception.AuthenticationException on bad credentials or role mismatch
     * @throws com.pos.business.exception.DatabaseUnavailableException if the database is down
     */
    User login(String username, String password, Role role);

    /** Ends the current session. */
    void logout();

    /** @return the logged-in user, or null */
    User getCurrentUser();
}
