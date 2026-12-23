package com.example.enterprise.application.port;

import java.util.UUID;

public interface TwoFactorAuthService {

    record TotpSetup(String secret, String qrUrl) {}

    boolean isEnabled(UUID userId);

    TotpSetup setup(UUID userId, String username);

    void enable(UUID userId, String code);

    void disable(UUID userId, String code);

    boolean verifyCode(UUID userId, String code);
}
