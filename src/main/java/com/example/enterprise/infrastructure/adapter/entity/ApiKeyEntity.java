package com.example.enterprise.infrastructure.adapter.entity;

import com.example.enterprise.domain.apikey.ApiKey;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@Table(name = "api_keys")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiKeyEntity {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "key_prefix", nullable = false, length = 8)
    private String keyPrefix;

    @Column(name = "key_hash", nullable = false, length = 128)
    private String keyHash;

    @Column(nullable = false, length = 500)
    private String scopes;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static ApiKeyEntity fromDomain(ApiKey apiKey) {
        return ApiKeyEntity.builder()
                .id(apiKey.id())
                .name(apiKey.name())
                .keyPrefix(apiKey.keyPrefix())
                .keyHash(apiKey.keyHash())
                .scopes(String.join(",", apiKey.scopes()))
                .expiresAt(apiKey.expiresAt())
                .lastUsedAt(apiKey.lastUsedAt())
                .active(apiKey.active())
                .createdAt(apiKey.createdAt())
                .build();
    }

    public ApiKey toDomain() {
        Set<String> scopeSet = Arrays.stream(this.scopes.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        return new ApiKey(
                this.id,
                this.name,
                this.keyPrefix,
                this.keyHash,
                scopeSet,
                this.expiresAt,
                this.lastUsedAt,
                this.active,
                this.createdAt
        );
    }
}
