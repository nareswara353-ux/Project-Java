package com.example.enterprise.interfaces.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TotpCodeRequest(
        @NotBlank(message = "TOTP code is required")
        @Size(min = 6, max = 6, message = "Code must be 6 digits")
        String code
) {}
