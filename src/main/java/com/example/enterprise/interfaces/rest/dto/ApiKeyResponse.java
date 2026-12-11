package com.example.enterprise.interfaces.rest.dto;

import com.example.enterprise.domain.apikey.ApiKey;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record ApiKeyResponse(
        UUID id,
        String name,
        String keyPrefix,
        Set<String> scopes,
        Instant expiresAt,
        Instant lastUsedAt,
        boolean active,
        Instant createdAt
) {
    public static ApiKeyResponse from(ApiKey apiKey) {
        return new ApiKeyResponse(
                apiKey.id(),
                apiKey.name(),
                apiKey.keyPrefix(),
                apiKey.scopes(),
                apiKey.expiresAt(),
                apiKey.lastUsedAt(),
                apiKey.active(),
                apiKey.createdAt()
        );
    }
}
