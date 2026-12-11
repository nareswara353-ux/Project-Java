package com.example.enterprise.domain.port;

import com.example.enterprise.domain.apikey.ApiKey;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApiKeyRepository {
    ApiKey save(ApiKey apiKey);
    Optional<ApiKey> findById(UUID id);
    Optional<ApiKey> findByKeyHash(String keyHash);
    List<ApiKey> findAll();
    void updateLastUsed(UUID id, Instant now);
}
