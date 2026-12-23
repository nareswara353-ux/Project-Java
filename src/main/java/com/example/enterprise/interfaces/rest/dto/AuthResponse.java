package com.example.enterprise.interfaces.rest.dto;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        String username,
        boolean twoFactorRequired,
        String twoFactorToken
) {
    public static AuthResponse of(String accessToken, String refreshToken, long expiresInMs, String username) {
        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                expiresInMs / 1000,
                username,
                false,
                null
        );
    }

    public static AuthResponse twoFactorRequired(String username, String challengeToken) {
        return new AuthResponse(
                null,
                null,
                "Bearer",
                0,
                username,
                true,
                challengeToken
        );
    }
}
