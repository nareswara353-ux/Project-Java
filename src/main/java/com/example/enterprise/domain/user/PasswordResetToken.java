package com.example.enterprise.domain.user;

import java.time.Instant;
import java.util.UUID;

public record PasswordResetToken(
        UUID id,
        UUID userId,
        String tokenHash,
        Instant expiresAt,
        boolean used,
        Instant createdAt
) {
    public boolean isUsable(Instant now) {
        return !used && expiresAt.isAfter(now);
    }
}
