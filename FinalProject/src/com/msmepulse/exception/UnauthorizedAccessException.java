package com.msmepulse.exception;

public class UnauthorizedAccessException extends AppException {
    private static final long serialVersionUID = 1L;

    public UnauthorizedAccessException(String message) {
        super(message);
    }
}
