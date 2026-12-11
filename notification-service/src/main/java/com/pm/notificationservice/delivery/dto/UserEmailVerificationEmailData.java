package com.pm.notificationservice.delivery.dto;

import java.time.Instant;

public record UserEmailVerificationEmailData(
        String recipientEmail,
        String recipientName,
        String verificationUrl,
        Instant expiresAt
) {
}