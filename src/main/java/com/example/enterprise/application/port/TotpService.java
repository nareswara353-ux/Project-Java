package com.example.enterprise.application.port;

public interface TotpService {
    String generateSecret();
    boolean verifyCode(String secret, String code);
}
