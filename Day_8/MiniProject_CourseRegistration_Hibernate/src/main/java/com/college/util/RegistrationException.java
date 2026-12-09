package com.college.util;

/**
 * Checked business exception raised when a course registration or drop rule fails
 * (for example: no available seats, duplicate registration, or missing course).
 */
public class RegistrationException extends Exception {

    private static final long serialVersionUID = 1L;

    public RegistrationException(String message) {
        super(message);
    }

    public RegistrationException(String message, Throwable cause) {
        super(message, cause);
    }
}
