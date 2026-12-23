package com.example.enterprise.application.service;

import com.example.enterprise.application.port.EmailService;
import com.example.enterprise.domain.email.EmailMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class WelcomeEmailListener {

    private final EmailService emailService;

    @Async
    @EventListener
    public void onUserRegistered(UserRegisteredEvent event) {
        try {
            EmailMessage message = EmailMessage.plain(
                    event.email(),
                    "Welcome to Java Enterprise Portfolio",
                    String.format(
                            "Hi %s,\n\n" +
                            "Welcome to Java Enterprise Portfolio! Your account has been created.\n\n" +
                            "You can now log in and start using the API.\n\n" +
                            "Best regards,\n" +
                            "Java Enterprise Portfolio Team",
                            event.username()
                    )
            );
            emailService.send(message);
            log.info("Welcome email sent to user: {}", event.username());
        } catch (Exception e) {
            log.warn("Failed to send welcome email to {}: {}", event.username(), e.getMessage());
        }
    }

    public record UserRegisteredEvent(String username, String email) {}
}
