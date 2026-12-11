package com.example.enterprise.interfaces.rest.dto;

public record ApiKeyCreateResponse(
        String plainKey,
        ApiKeyResponse apiKey
) {}
