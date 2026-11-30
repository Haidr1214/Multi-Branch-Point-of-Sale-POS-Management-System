package com.pos.business.exception;

/** The database cannot be reached; callers may fall back to offline behaviour. */
public class DatabaseUnavailableException extends ServiceException {
    private static final long serialVersionUID = 1L;

    public DatabaseUnavailableException(String message) {
        super(message);
    }

    public DatabaseUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
