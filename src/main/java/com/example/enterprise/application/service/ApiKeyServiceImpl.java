package com.example.enterprise.application.service;

import com.example.enterprise.application.port.ApiKeyService;
import com.example.enterprise.domain.apikey.ApiKey;
import com.example.enterprise.domain.port.ApiKeyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ApiKeyServiceImpl implements ApiKeyService {

    private static final String PREFIX = "pk_";
    private static final int RANDOM_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ApiKeyRepository apiKeyRepository;

    @Override
    public CreateResult create(String name, Set<String> scopes, Duration ttl) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("API key name is required");
        }
        if (scopes == null || scopes.isEmpty()) {
            throw new IllegalArgumentException("At least one scope is required");
        }

        String plainKey = generatePlainKey();
        String hash = sha256(plainKey);
        Instant now = Instant.now();
        Instant expiresAt = ttl != null ? now.plus(ttl) : null;

        ApiKey apiKey = new ApiKey(
                UUID.randomUUID(),
                name,
                plainKey.substring(0, 11),
                hash,
                Set.copyOf(scopes),
                expiresAt,
                null,
                true,
                now
        );

        ApiKey saved = apiKeyRepository.save(apiKey);
        log.info("API key created: name={}, prefix={}, scopes={}", name, saved.keyPrefix(), scopes);
        return new CreateResult(plainKey, saved);
    }

    @Override
    @Transactional
    public Optional<ApiKey> validate(String plainKey) {
        if (plainKey == null || plainKey.isBlank()) {
            return Optional.empty();
        }
        String hash = sha256(plainKey);
        Optional<ApiKey> found = apiKeyRepository.findByKeyHash(hash);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        ApiKey apiKey = found.get();
        Instant now = Instant.now();
        if (!apiKey.isUsable(now)) {
            log.debug("API key prefix={} not usable (active={}, expired={})",
                    apiKey.keyPrefix(), apiKey.active(), apiKey.isExpired(now));
            return Optional.empty();
        }
        apiKeyRepository.updateLastUsed(apiKey.id(), now);
        return Optional.of(apiKey.withLastUsed(now));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApiKey> list() {
        return apiKeyRepository.findAll();
    }

    @Override
    @Transactional
    public void revoke(UUID id) {
        ApiKey apiKey = apiKeyRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("API key not found: " + id));
        apiKeyRepository.save(apiKey.withActive(false));
        log.info("API key revoked: id={}, name={}", id, apiKey.name());
    }

    private String generatePlainKey() {
        byte[] bytes = new byte[RANDOM_BYTES];
        RANDOM.nextBytes(bytes);
        return PREFIX + HexFormat.of().formatHex(bytes);
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
