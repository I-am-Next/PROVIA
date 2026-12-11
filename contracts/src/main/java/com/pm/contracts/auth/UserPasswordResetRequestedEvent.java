package com.pm.contracts.auth;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record UserPasswordResetRequestedEvent(
        UUID eventId,
        int eventVersion,
        Instant occurredAt,
        UUID userId,
        String recipientEmail,
        String recipientName,
        Instant expiresAt,
        String encryptedToken
) implements DomainEvent {

    public UserPasswordResetRequestedEvent {
        Objects.requireNonNull(eventId, "Event ID is required.");
        Objects.requireNonNull(occurredAt, "Occurrence time is required.");
        Objects.requireNonNull(userId, "User ID is required.");
        Objects.requireNonNull(expiresAt, "Expiry time is required.");

        if (eventVersion < 1) {
            throw new IllegalArgumentException("Event version must be positive.");
        }
        if (recipientEmail == null || recipientEmail.isBlank()) {
            throw new IllegalArgumentException("Recipient email is required.");
        }
        if (recipientName == null || recipientName.isBlank()) {
            throw new IllegalArgumentException("Recipient name is required.");
        }
        if (encryptedToken == null || encryptedToken.isBlank()) {
            throw new IllegalArgumentException("Encrypted token is required.");
        }
        if (!expiresAt.isAfter(occurredAt)) {
            throw new IllegalArgumentException("Expiry must be after occurrence time.");
        }
    }

    @Override
    public String eventType() {
        return "USER_PASSWORD_RESET_REQUESTED";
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
