package com.example.enterprise.infrastructure.adapter;

import com.example.enterprise.domain.port.PasswordResetTokenRepository;
import com.example.enterprise.domain.user.PasswordResetToken;
import com.example.enterprise.infrastructure.adapter.entity.PasswordResetTokenEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class PasswordResetTokenRepositoryAdapter implements PasswordResetTokenRepository {

    private final JpaPasswordResetTokenRepository jpaRepo;

    @Override
    public PasswordResetToken save(PasswordResetToken token) {
        return jpaRepo.save(PasswordResetTokenEntity.fromDomain(token)).toDomain();
    }

    @Override
    public Optional<PasswordResetToken> findByTokenHash(String hash) {
        return jpaRepo.findByTokenHash(hash).map(PasswordResetTokenEntity::toDomain);
    }

    @Override
    public void markUsed(UUID id) {
        jpaRepo.findById(id).ifPresent(entity -> {
            entity.setUsed(true);
            jpaRepo.save(entity);
        });
    }

    @Override
    public long deleteByExpiresAtBefore(Instant cutoff) {
        return jpaRepo.deleteByExpiresAtBefore(cutoff);
    }
}
