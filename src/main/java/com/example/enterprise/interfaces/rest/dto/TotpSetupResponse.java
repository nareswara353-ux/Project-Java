package com.example.enterprise.interfaces.rest.dto;

public record TotpSetupResponse(
        String secret,
        String qrUrl
) {}
