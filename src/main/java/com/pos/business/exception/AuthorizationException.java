package com.pos.business.exception;

/** The current user lacks the permission needed for the operation. */
public class AuthorizationException extends ServiceException {
    private static final long serialVersionUID = 1L;

    public AuthorizationException(String message) {
        super(message);
    }

    public AuthorizationException(String message, Throwable cause) {
        super(message, cause);
    }
}
