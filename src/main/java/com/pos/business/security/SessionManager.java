package com.pos.business.security;

import com.pos.model.User;

/** Singleton holding the user who is currently logged in. */
public final class SessionManager {
    private static final SessionManager INSTANCE = new SessionManager();

    private volatile User currentUser;

    private SessionManager() { }

    /** @return the shared instance */
    public static SessionManager getInstance() { return INSTANCE; }

    /** @return the logged-in user, or null */
    public User getCurrentUser() { return currentUser; }

    /** Sets the logged-in user. */
    public void setCurrentUser(User user) { this.currentUser = user; }

    /** @return true if somebody is logged in */
    public boolean isLoggedIn() { return currentUser != null; }

    /** Ends the session. */
    public void clear() { this.currentUser = null; }
}
