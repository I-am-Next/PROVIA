package com.pm.authservice.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResendEmailVerificationRequest(

        @NotBlank(message = "Email is required")
        @Email(message = "Email address is invalid")
        @Size(max = 320, message = "Email address is too long")
        String email

) {
}