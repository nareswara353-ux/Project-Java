package com.example.enterprise.domain.email;

public record EmailMessage(
        String to,
        String subject,
        String body,
        boolean html
) {
    public static EmailMessage plain(String to, String subject, String body) {
        return new EmailMessage(to, subject, body, false);
    }

    public static EmailMessage html(String to, String subject, String body) {
        return new EmailMessage(to, subject, body, true);
    }
}
