package com.pm.notificationservice.delivery.dto;

import java.time.Instant;
import java.util.Objects;

public record AdminInvitationEmailData(
        String recipientEmail,
        String recipientName,
        String invitationUrl,
        Instant expiresAt
) {

    public AdminInvitationEmailData {
        recipientEmail = requireText(
                recipientEmail,
                "Recipient email is required."
        );

        recipientName = requireText(
                recipientName,
                "Recipient name is required."
        );

        invitationUrl = requireText(
                invitationUrl,
                "Invitation URL is required."
        );

        Objects.requireNonNull(
                expiresAt,
                "Invitation expiry is required."
        );
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }

        return value.trim();
    }
}