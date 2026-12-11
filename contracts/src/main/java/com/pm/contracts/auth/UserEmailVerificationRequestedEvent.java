package com.pm.contracts.auth;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record UserEmailVerificationRequestedEvent(
        UUID eventId,
        int eventVersion,
        Instant occurredAt,
        UUID userId,
        String recipientEmail,
        String recipientName,
        Instant expiresAt,
        String encryptedToken
) implements DomainEvent {

    public UserEmailVerificationRequestedEvent {
        if (eventId == null) {
            throw new IllegalArgumentException("Event ID is required.");
        }

        if (eventVersion < 1) {
            throw new IllegalArgumentException(
                    "Event version must be positive."
            );
        }

        if (occurredAt == null) {
            throw new IllegalArgumentException(
                    "Event occurrence time is required."
            );
        }

        if (userId == null) {
            throw new IllegalArgumentException("User ID is required.");
        }

        if (recipientEmail == null || recipientEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Recipient email is required."
            );
        }

        if (recipientName == null || recipientName.isBlank()) {
            throw new IllegalArgumentException(
                    "Recipient name is required."
            );
        }

        if (expiresAt == null) {
            throw new IllegalArgumentException(
                    "Verification expiry is required."
            );
        }

        if (encryptedToken == null || encryptedToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Encrypted verification token is required."
            );
        }
    }

    @Override
    public String eventType() {
        return "USER_EMAIL_VERIFICATION_REQUESTED";
    }

    @Override
    public UUID aggregateId() {
        return userId;
    }

    @Override
    public String aggregateType() {
        return "USER";
    }
}