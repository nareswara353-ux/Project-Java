package com.example.enterprise.application.port;

import com.example.enterprise.domain.email.EmailMessage;

public interface EmailService {
    void send(EmailMessage message);
}
