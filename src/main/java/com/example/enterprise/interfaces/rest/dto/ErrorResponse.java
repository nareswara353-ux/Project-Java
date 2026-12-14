package com.example.enterprise.interfaces.rest.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        List<Map<String, String>> validationErrors,
        String code
) {
    public ErrorResponse(Instant timestamp, int status, String error, String message) {
        this(timestamp, status, error, message, null, null);
    }

    public ErrorResponse(Instant timestamp, int status, String error, String message,
                         List<Map<String, String>> validationErrors) {
        this(timestamp, status, error, message, validationErrors, null);
    }
}
