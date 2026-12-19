package com.example.enterprise.infrastructure.adapter.entity;

import com.example.enterprise.domain.user.PasswordResetToken;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "password_reset_tokens")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PasswordResetTokenEntity {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "token_hash", nullable = false, length = 128, unique = true)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    @Builder.Default
    private boolean used = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static PasswordResetTokenEntity fromDomain(PasswordResetToken token) {
        return PasswordResetTokenEntity.builder()
                .id(token.id())
                .userId(token.userId())
                .tokenHash(token.tokenHash())
                .expiresAt(token.expiresAt())
                .used(token.used())
                .createdAt(token.createdAt())
                .build();
    }

    public PasswordResetToken toDomain() {
        return new PasswordResetToken(id, userId, tokenHash, expiresAt, used, createdAt);
    }
}
