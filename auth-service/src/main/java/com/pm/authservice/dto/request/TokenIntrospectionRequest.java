package com.pm.authservice.dto.request;

import jakarta.validation.constraints.NotBlank;

public record TokenIntrospectionRequest(
        @NotBlank(message = "Access token is required")
        String token
) {
}