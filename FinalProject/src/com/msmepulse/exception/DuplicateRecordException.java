package com.msmepulse.exception;

public class DuplicateRecordException extends AppException {
    private static final long serialVersionUID = 1L;
    private final String field;

    public DuplicateRecordException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
