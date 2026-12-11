package com.example.enterprise.application.port;

import com.example.enterprise.domain.apikey.ApiKey;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface ApiKeyService {

    record CreateResult(String plainKey, ApiKey apiKey) {}

    CreateResult create(String name, Set<String> scopes, Duration ttl);

    Optional<ApiKey> validate(String plainKey);

    List<ApiKey> list();

    void revoke(UUID id);
}
