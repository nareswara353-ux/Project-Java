package com.example.enterprise.application.port;

public interface TokenBlacklistService {
    void revoke(String jti, long ttlSeconds);
    boolean isRevoked(String jti);
}
