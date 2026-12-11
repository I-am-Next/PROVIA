package com.pm.authservice.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordResetRequest(

        @NotBlank(message = "Email is required")
        @Email(message = "A valid email address is required")
        @Size(max = 255, message = "Email address is too long")
        String email

) {
}
