package com.pm.authservice.dto.response;

import java.util.UUID;

public record RegistrationResponse(
        UUID userId,
        String email,
        boolean verificationRequired,
        String message
) {
}