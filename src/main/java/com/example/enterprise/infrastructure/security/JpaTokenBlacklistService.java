package com.example.enterprise.infrastructure.security;

import com.example.enterprise.application.port.TokenBlacklistService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class JpaTokenBlacklistService implements TokenBlacklistService {

    private final JpaTokenBlacklistRepository repository;

    @Override
    @Transactional
    public void revoke(String jti, long ttlSeconds) {
        if (repository.existsByJti(jti)) {
            log.debug("Token jti={} already revoked", jti);
            return;
        }
        Instant now = Instant.now();
        TokenBlacklistEntity entity = TokenBlacklistEntity.builder()
                .id(UUID.randomUUID())
                .jti(jti)
                .expiresAt(now.plusSeconds(ttlSeconds))
                .createdAt(now)
                .build();
        repository.save(entity);
        log.info("Token revoked: jti={}, ttl={}s", jti, ttlSeconds);
    }

    @Override
    public boolean isRevoked(String jti) {
        return repository.existsByJtiAndExpiresAtAfter(jti, Instant.now());
    }
}
