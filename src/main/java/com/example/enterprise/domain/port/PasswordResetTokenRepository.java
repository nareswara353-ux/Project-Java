package com.example.enterprise.domain.port;

import com.example.enterprise.domain.user.PasswordResetToken;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepository {
    PasswordResetToken save(PasswordResetToken token);
    Optional<PasswordResetToken> findByTokenHash(String hash);
    void markUsed(UUID id);
    long deleteByExpiresAtBefore(Instant cutoff);
}
