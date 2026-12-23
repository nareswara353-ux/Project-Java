package com.example.enterprise.application.service;

import com.example.enterprise.application.port.AuthService;
import com.example.enterprise.config.JwtProperties;
import com.example.enterprise.domain.exception.DuplicateProductException;
import com.example.enterprise.domain.port.UserRepository;
import com.example.enterprise.domain.user.Role;
import com.example.enterprise.domain.user.User;
import com.example.enterprise.application.port.TokenService;
import com.example.enterprise.application.port.TwoFactorAuthService;
import com.example.enterprise.domain.exception.TwoFactorRequiredException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;
    private final TwoFactorAuthService twoFactorAuthService;
    private final ApplicationEventPublisher eventPublisher;
    private final JwtProperties jwtProperties;

    @Override
    @Transactional(readOnly = true)
    public AuthTokens login(String username, String password) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, password));
        } catch (BadCredentialsException ex) {
            log.warn("Login failed for user: {}", username);
            throw new BadCredentialsException("Invalid username or password");
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));

        if (twoFactorAuthService.isEnabled(user.id())) {
            String challengeToken = tokenService.generateTwoFactorChallengeToken(user);
            throw new TwoFactorRequiredException(user.username(), challengeToken);
        }

        return issueTokens(user);
    }

    @Override
    @Transactional
    public AuthTokens register(String username, String password, Set<Role> roles) {
        if (userRepository.existsByUsername(username)) {
            throw new DuplicateProductException("Username '" + username + "' already exists");
        }

        Set<Role> effectiveRoles = (roles == null || roles.isEmpty())
                ? Set.of(Role.USER)
                : Set.copyOf(roles);

        User user = new User(
                UUID.randomUUID(),
                username,
                passwordEncoder.encode(password),
                effectiveRoles,
                true
        );

        User saved = userRepository.save(user);
        log.info("Registered new user: {} with roles {}", saved.username(), saved.roles());
        
        eventPublisher.publishEvent(new WelcomeEmailListener.UserRegisteredEvent(
                saved.username(), saved.username() + "@portfolio.local"));
        
        return issueTokens(saved);
    }


    @Override
    @Transactional
    public void changePassword(String username, String currentPassword, String newPassword) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("User not found"));

        if (!passwordEncoder.matches(currentPassword, user.password())) {
            log.warn("Password change failed for user {}: current password mismatch", username);
            throw new BadCredentialsException("Current password is incorrect");
        }

        if (currentPassword.equals(newPassword)) {
            throw new IllegalArgumentException("New password must differ from current password");
        }

        User updated = user.withPassword(passwordEncoder.encode(newPassword));
        userRepository.save(updated);
        log.info("Password changed successfully for user: {}", username);
    }


    @Override
    @Transactional
    public AuthTokens verifyTwoFactorLogin(String challengeToken, String code) {
        if (!tokenService.isTwoFactorChallengeToken(challengeToken)) {
            throw new BadCredentialsException("Invalid 2FA challenge token");
        }

        String username = tokenService.extractUsername(challengeToken);
        if (!tokenService.isTokenValid(challengeToken, username)) {
            throw new BadCredentialsException("2FA challenge expired or already used");
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("User not found"));

        if (!twoFactorAuthService.verifyCode(user.id(), code)) {
            throw new BadCredentialsException("Invalid TOTP code");
        }

        tokenService.revoke(challengeToken);
        log.info("2FA verification succeeded for user: {}", username);
        return issueTokens(user);
    }

    private AuthTokens issueTokens(User user) {
        String accessToken = tokenService.generateAccessToken(user);
        String refreshToken = tokenService.generateRefreshToken(user);
        return new AuthTokens(
                accessToken,
                refreshToken,
                jwtProperties.getExpirationMs(),
                user.username()
        );
    }
}
