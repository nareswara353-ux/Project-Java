package com.example.enterprise.application.service;

import com.example.enterprise.application.port.TotpService;
import com.example.enterprise.application.port.TwoFactorAuthService;
import com.example.enterprise.domain.port.TwoFactorAuthRepository;
import com.example.enterprise.domain.twofactor.TwoFactorAuth;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class TwoFactorAuthServiceImpl implements TwoFactorAuthService {

    private static final String ISSUER = "Java Enterprise Portfolio";

    private final TwoFactorAuthRepository repository;
    private final TotpService totpService;

    @Override
    public boolean isEnabled(UUID userId) {
        return repository.findById(userId)
                .map(TwoFactorAuth::enabled)
                .orElse(false);
    }

    @Override
    public TotpSetup setup(UUID userId, String username) {
        if (isEnabled(userId)) {
            throw new IllegalStateException("2FA already enabled; disable before re-setup");
        }
        String secret = totpService.generateSecret();
        String qrUrl = buildQrUrl(username, secret);

        repository.save(new TwoFactorAuth(userId, secret, false, Instant.now(), null));
        log.info("2FA setup initiated for user: {}", username);
        return new TotpSetup(secret, qrUrl);
    }

    @Override
    public void enable(UUID userId, String code) {
        TwoFactorAuth auth = repository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("2FA not set up; call /setup first"));
        if (auth.enabled()) {
            throw new IllegalStateException("2FA already enabled");
        }
        if (!totpService.verifyCode(auth.totpSecret(), code)) {
            throw new IllegalArgumentException("Invalid TOTP code");
        }
        repository.save(auth.enabled());
        log.info("2FA enabled for user: {}", userId);
    }

    @Override
    public void disable(UUID userId, String code) {
        TwoFactorAuth auth = repository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("2FA is not enabled"));
        if (!auth.enabled()) {
            throw new IllegalArgumentException("2FA is not enabled");
        }
        if (!totpService.verifyCode(auth.totpSecret(), code)) {
            throw new IllegalArgumentException("Invalid TOTP code");
        }
        repository.save(auth.disabled());
        log.info("2FA disabled for user: {}", userId);
    }

    @Override
    public boolean verifyCode(UUID userId, String code) {
        return repository.findById(userId)
                .map(TwoFactorAuth::totpSecret)
                .map(secret -> totpService.verifyCode(secret, code))
                .orElse(false);
    }

    private String buildQrUrl(String username, String secret) {
        try {
            return String.format(
                    "otpauth://totp/%s:%s?secret=%s&issuer=%s",
                    URLEncoder.encode(ISSUER, StandardCharsets.UTF_8),
                    URLEncoder.encode(username, StandardCharsets.UTF_8),
                    secret,
                    URLEncoder.encode(ISSUER, StandardCharsets.UTF_8)
            );
        } catch (Exception e) {
            throw new IllegalStateException("Failed to build QR URL", e);
        }
    }
}
