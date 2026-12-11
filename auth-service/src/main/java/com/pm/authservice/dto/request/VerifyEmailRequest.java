package com.pm.authservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VerifyEmailRequest(

        @NotBlank(message = "Verification token is required")
        @Size(max = 512, message = "Verification token is invalid")
        String token

) {
}