package com.example.enterprise.domain.exception;

public class FeatureNotAvailableException extends RuntimeException {
    public FeatureNotAvailableException(String feature) {
        super("Feature not available: " + feature);
    }
}
