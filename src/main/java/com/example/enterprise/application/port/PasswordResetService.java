package com.example.enterprise.application.port;

public interface PasswordResetService {
    void requestReset(String username);
    void resetPassword(String token, String newPassword);
}
