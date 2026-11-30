package com.pos.business.exception;

/** Login failed (unknown user, wrong password or role). */
public class AuthenticationException extends ServiceException {
    private static final long serialVersionUID = 1L;

    public AuthenticationException(String message) {
        super(message);
    }

    public AuthenticationException(String message, Throwable cause) {
        super(message, cause);
    }
}
