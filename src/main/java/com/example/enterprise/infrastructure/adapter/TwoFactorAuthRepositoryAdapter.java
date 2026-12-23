package com.example.enterprise.infrastructure.adapter;

import com.example.enterprise.domain.port.TwoFactorAuthRepository;
import com.example.enterprise.domain.twofactor.TwoFactorAuth;
import com.example.enterprise.infrastructure.adapter.entity.TwoFactorAuthEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class TwoFactorAuthRepositoryAdapter implements TwoFactorAuthRepository {

    private final JpaTwoFactorAuthRepository jpaRepository;

    @Override
    public TwoFactorAuth save(TwoFactorAuth auth) {
        return jpaRepository.save(TwoFactorAuthEntity.fromDomain(auth)).toDomain();
    }

    @Override
    public Optional<TwoFactorAuth> findById(UUID userId) {
        return jpaRepository.findById(userId).map(TwoFactorAuthEntity::toDomain);
    }

    @Override
    public void deleteById(UUID userId) {
        jpaRepository.deleteById(userId);
    }
}
