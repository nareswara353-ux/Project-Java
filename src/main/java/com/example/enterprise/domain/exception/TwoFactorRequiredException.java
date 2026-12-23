package com.example.enterprise.domain.exception;

public class TwoFactorRequiredException extends RuntimeException {

    private final String username;
    private final String challengeToken;

    public TwoFactorRequiredException(String username, String challengeToken) {
        super("Two-factor authentication required");
        this.username = username;
        this.challengeToken = challengeToken;
    }

    public String getUsername() {
        return username;
    }

    public String getChallengeToken() {
        return challengeToken;
    }
}
