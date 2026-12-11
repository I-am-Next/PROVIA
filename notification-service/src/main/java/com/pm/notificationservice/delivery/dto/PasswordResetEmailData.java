package com.pm.notificationservice.delivery.dto;

import java.time.Instant;

public record PasswordResetEmailData(
        String recipientEmail,
        String recipientName,
        String resetUrl,
        Instant expiresAt
) {
}
