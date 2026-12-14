package com.example.enterprise.interfaces.rest;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    PRODUCT_NOT_FOUND("PRODUCT_NOT_FOUND", HttpStatus.NOT_FOUND),
    DUPLICATE_PRODUCT("DUPLICATE_PRODUCT", HttpStatus.CONFLICT),
    OPTIMISTIC_LOCK("OPTIMISTIC_LOCK_CONFLICT", HttpStatus.CONFLICT),
    FEATURE_NOT_AVAILABLE("FEATURE_NOT_AVAILABLE", HttpStatus.SERVICE_UNAVAILABLE),
    VALIDATION_FAILED("VALIDATION_FAILED", HttpStatus.BAD_REQUEST),
    INVALID_ARGUMENT("INVALID_ARGUMENT", HttpStatus.BAD_REQUEST),
    MALFORMED_JSON("MALFORMED_JSON", HttpStatus.BAD_REQUEST),
    UNAUTHORIZED("UNAUTHORIZED", HttpStatus.UNAUTHORIZED),
    FORBIDDEN("FORBIDDEN", HttpStatus.FORBIDDEN),
    INTERNAL_ERROR("INTERNAL_ERROR", HttpStatus.INTERNAL_SERVER_ERROR);

    private final String code;
    private final HttpStatus status;

    ErrorCode(String code, HttpStatus status) {
        this.code = code;
        this.status = status;
    }

    public String code() {
        return code;
    }

    public HttpStatus status() {
        return status;
    }
}
