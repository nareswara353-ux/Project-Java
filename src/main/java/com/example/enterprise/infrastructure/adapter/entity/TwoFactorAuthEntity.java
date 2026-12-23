package com.example.enterprise.infrastructure.adapter.entity;

import com.example.enterprise.domain.twofactor.TwoFactorAuth;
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
@Table(name = "two_factor_auth")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TwoFactorAuthEntity {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "totp_secret", nullable = false, length = 64)
    private String totpSecret;

    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    public static TwoFactorAuthEntity fromDomain(TwoFactorAuth auth) {
        return TwoFactorAuthEntity.builder()
                .userId(auth.userId())
                .totpSecret(auth.totpSecret())
                .enabled(auth.enabled())
                .createdAt(auth.createdAt())
                .updatedAt(auth.updatedAt())
                .build();
    }

    public TwoFactorAuth toDomain() {
        return new TwoFactorAuth(userId, totpSecret, enabled, createdAt, updatedAt);
    }
}
