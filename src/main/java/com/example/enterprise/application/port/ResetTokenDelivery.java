package com.example.enterprise.application.port;

public interface ResetTokenDelivery {
    void deliver(String username, String plainToken);
}
