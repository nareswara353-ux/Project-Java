package com.example.enterprise.infrastructure.email;

import com.example.enterprise.application.port.EmailService;
import com.example.enterprise.domain.email.EmailMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class SmartEmailService implements EmailService {

    private final JavaMailSender mailSender;
    private final boolean smtpEnabled;
    private final String fromAddress;

    public SmartEmailService(JavaMailSender mailSender,
                             @Value("${app.email.enabled:false}") boolean smtpEnabled,
                             @Value("${app.email.from:noreply@portfolio.local}") String fromAddress) {
        this.mailSender = mailSender;
        this.smtpEnabled = smtpEnabled;
        this.fromAddress = fromAddress;
    }

    @Override
    public void send(EmailMessage message) {
        if (smtpEnabled) {
            sendViaSmtp(message);
        } else {
            logEmail(message);
        }
    }

    private void sendViaSmtp(EmailMessage message) {
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(fromAddress);
            mail.setTo(message.to());
            mail.setSubject(message.subject());
            mail.setText(message.body());
            mailSender.send(mail);
            log.info("Email sent via SMTP to: {}", message.to());
        } catch (Exception e) {
            log.warn("Failed to send email via SMTP to {}: {}", message.to(), e.getMessage());
        }
    }

    private void logEmail(EmailMessage message) {
        log.info("=== EMAIL (dev mode, SMTP disabled) ===");
        log.info("To      : {}", message.to());
        log.info("Subject : {}", message.subject());
        log.info("Body    : {}", message.body());
        log.info("========================================");
    }
}
