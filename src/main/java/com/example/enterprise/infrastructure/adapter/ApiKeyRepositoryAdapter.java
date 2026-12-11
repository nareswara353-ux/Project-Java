package com.example.enterprise.infrastructure.adapter;

import com.example.enterprise.domain.apikey.ApiKey;
import com.example.enterprise.domain.port.ApiKeyRepository;
import com.example.enterprise.infrastructure.adapter.entity.ApiKeyEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class ApiKeyRepositoryAdapter implements ApiKeyRepository {

    private final JpaApiKeyRepository jpaApiKeyRepository;

    @Override
    public ApiKey save(ApiKey apiKey) {
        ApiKeyEntity entity = ApiKeyEntity.fromDomain(apiKey);
        return jpaApiKeyRepository.save(entity).toDomain();
    }

    @Override
    public Optional<ApiKey> findById(UUID id) {
        return jpaApiKeyRepository.findById(id).map(ApiKeyEntity::toDomain);
    }

    @Override
    public Optional<ApiKey> findByKeyHash(String keyHash) {
        return jpaApiKeyRepository.findByKeyHash(keyHash).map(ApiKeyEntity::toDomain);
    }

    @Override
    public List<ApiKey> findAll() {
        return jpaApiKeyRepository.findAll().stream()
                .map(ApiKeyEntity::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void updateLastUsed(UUID id, Instant now) {
        jpaApiKeyRepository.findById(id).ifPresent(entity -> {
            entity.setLastUsedAt(now);
            jpaApiKeyRepository.save(entity);
        });
    }
}
