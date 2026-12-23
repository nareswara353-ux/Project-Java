package com.example.enterprise.domain.twofactor;

import java.time.Instant;
import java.util.UUID;

public record TwoFactorAuth(
        UUID userId,
        String totpSecret,
        boolean enabled,
        Instant createdAt,
        Instant updatedAt
) {
    public TwoFactorAuth enabled() {
        return new TwoFactorAuth(userId, totpSecret, true, createdAt, Instant.now());
    }

    public TwoFactorAuth disabled() {
        return new TwoFactorAuth(userId, totpSecret, false, createdAt, Instant.now());
    }
}
