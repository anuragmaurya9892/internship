package com.college.util;

/**
 * Unchecked wrapper for database access (SQLException) failures so Servlets can handle them cleanly.
 */
public class DataAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
