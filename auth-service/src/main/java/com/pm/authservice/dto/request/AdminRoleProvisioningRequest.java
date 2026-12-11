package com.pm.authservice.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminRoleProvisioningRequest(

        @NotBlank(message = "Email is required")
        @Email(message = "A valid email address is required")
        @Size(max = 254, message = "Email address is too long")
        String email

) {
}
