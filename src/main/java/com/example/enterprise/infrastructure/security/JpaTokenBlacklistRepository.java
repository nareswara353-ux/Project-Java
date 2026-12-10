package com.example.enterprise.infrastructure.security;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.UUID;

@Repository
public interface JpaTokenBlacklistRepository extends JpaRepository<TokenBlacklistEntity, UUID> {

    boolean existsByJti(String jti);

    boolean existsByJtiAndExpiresAtAfter(String jti, Instant now);

    long deleteByExpiresAtBefore(Instant cutoff);
}
