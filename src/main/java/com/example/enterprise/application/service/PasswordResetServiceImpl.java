package com.example.enterprise.application.service;

import com.example.enterprise.application.port.PasswordResetService;
import com.example.enterprise.application.port.ResetTokenDelivery;
import com.example.enterprise.domain.port.PasswordResetTokenRepository;
import com.example.enterprise.domain.port.UserRepository;
import com.example.enterprise.domain.user.PasswordResetToken;
import com.example.enterprise.domain.user.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordResetServiceImpl implements PasswordResetService {

    private static final Duration TOKEN_TTL = Duration.ofMinutes(15);
    private static final int TOKEN_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final ResetTokenDelivery tokenDelivery;

    @Override
    @Transactional
    public void requestReset(String username) {
        userRepository.findByUsername(username).ifPresent(user -> {
            String plainToken = generateToken();
            String hash = sha256(plainToken);
            PasswordResetToken entity = new PasswordResetToken(
                    UUID.randomUUID(),
                    user.id(),
                    hash,
                    Instant.now().plus(TOKEN_TTL),
                    false,
                    Instant.now()
            );
            tokenRepository.save(entity);
            tokenDelivery.deliver(username, plainToken);
            log.info("Password reset requested for user: {}", username);
        });
    }

    @Override
    @Transactional
    public void resetPassword(String token, String newPassword) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Reset token is required");
        }
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("New password must be at least 8 characters");
        }

        String hash = sha256(token);
        PasswordResetToken found = tokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired reset token"));

        if (!found.isUsable(Instant.now())) {
            throw new IllegalArgumentException("Invalid or expired reset token");
        }

        User user = userRepository.findById(found.userId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        userRepository.save(user.withPassword(passwordEncoder.encode(newPassword)));
        tokenRepository.markUsed(found.id());
        log.info("Password reset completed for user: {}", user.username());
    }

    private String generateToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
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
