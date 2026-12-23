package com.example.enterprise.domain.port;

import com.example.enterprise.domain.twofactor.TwoFactorAuth;

import java.util.Optional;
import java.util.UUID;

public interface TwoFactorAuthRepository {
    TwoFactorAuth save(TwoFactorAuth auth);
    Optional<TwoFactorAuth> findById(UUID userId);
    void deleteById(UUID userId);
}
