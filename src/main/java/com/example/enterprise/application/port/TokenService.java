package com.example.enterprise.application.port;

import com.example.enterprise.domain.user.Role;
import com.example.enterprise.domain.user.User;

import java.util.Set;

public interface TokenService {
    String generateAccessToken(User user);
    String generateRefreshToken(User user);
    String extractUsername(String token);
    Set<Role> extractRoles(String token);
    long extractExpirationMillis(String token);
    boolean isAccessToken(String token);
    boolean isRefreshToken(String token);
    boolean isTokenValid(String token, String expectedUsername);
    void revoke(String token);
    boolean isRevoked(String token);
    String generateTwoFactorChallengeToken(User user);
    boolean isTwoFactorChallengeToken(String token);
}
