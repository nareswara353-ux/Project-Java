package com.example.enterprise.infrastructure.security;

import com.example.enterprise.application.port.ResetTokenDelivery;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class LoggingResetTokenDelivery implements ResetTokenDelivery {

    @Override
    public void deliver(String username, String plainToken) {
        log.info("PASSWORD RESET TOKEN for '{}': {}", username, plainToken);
    }
}
