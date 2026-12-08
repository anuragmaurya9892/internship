package com.msmepulse.exception;

public class InvalidStateTransitionException extends AppException {
    private static final long serialVersionUID = 1L;

    public InvalidStateTransitionException(String message) {
        super(message);
    }
}
