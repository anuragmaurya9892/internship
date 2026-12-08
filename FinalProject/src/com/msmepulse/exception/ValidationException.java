package com.msmepulse.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class ValidationException extends AppException {
    private static final long serialVersionUID = 1L;
    private final LinkedHashMap<String, String> fieldErrors;

    public ValidationException(String message) {
        super(message);
        this.fieldErrors = new LinkedHashMap<>();
    }

    public ValidationException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(fieldErrors);
    }

    public Map<String, String> getFieldErrors() {
        return Collections.unmodifiableMap(fieldErrors);
    }
}
