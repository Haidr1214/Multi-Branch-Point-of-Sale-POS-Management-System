package com.pos.business.exception;

/** Input or business-rule validation failed. */
public class ValidationException extends ServiceException {
    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
