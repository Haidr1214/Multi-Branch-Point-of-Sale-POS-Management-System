package com.pos.business.exception;

/** A sale or adjustment would take stock below zero. */
public class InsufficientStockException extends ServiceException {
    private static final long serialVersionUID = 1L;

    public InsufficientStockException(String message) {
        super(message);
    }

    public InsufficientStockException(String message, Throwable cause) {
        super(message, cause);
    }
}
