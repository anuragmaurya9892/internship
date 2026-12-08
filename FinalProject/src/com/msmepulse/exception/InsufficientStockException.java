package com.msmepulse.exception;

public class InsufficientStockException extends AppException {
    private static final long serialVersionUID = 1L;

    public InsufficientStockException(String message) {
        super(message);
    }
}
