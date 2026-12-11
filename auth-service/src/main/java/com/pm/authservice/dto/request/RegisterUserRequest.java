package com.pm.authservice.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RegisterUserRequest(

        @NotBlank(message = "Full name is required")
        String fullName,

        @Email(message = "Email is invalid")
        @NotBlank(message = "Email is required")
        String email,

        @NotBlank(message = "Password is required")
        String password,

        /*
         * Deprecated compatibility field.
         * Auth Service deliberately ignores this value.
         */
        @Deprecated
        RegistrationRole role

) {
}