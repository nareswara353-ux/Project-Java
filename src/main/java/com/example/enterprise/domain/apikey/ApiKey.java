package com.example.enterprise.domain.apikey;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record ApiKey(
        UUID id,
        String name,
        String keyPrefix,
        String keyHash,
        Set<String> scopes,
        Instant expiresAt,
        Instant lastUsedAt,
        boolean active,
        Instant createdAt
) {
    public boolean isExpired(Instant now) {
        return expiresAt != null && expiresAt.isBefore(now);
    }

    public boolean isUsable(Instant now) {
        return active && !isExpired(now);
    }

    public ApiKey withLastUsed(Instant now) {
        return new ApiKey(id, name, keyPrefix, keyHash, scopes, expiresAt, now, active, createdAt);
    }

    public ApiKey withActive(boolean newActive) {
        return new ApiKey(id, name, keyPrefix, keyHash, scopes, expiresAt, lastUsedAt, newActive, createdAt);
    }
}
