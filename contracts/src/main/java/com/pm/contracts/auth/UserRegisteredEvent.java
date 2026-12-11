package com.pm.contracts.auth;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record UserRegisteredEvent(

        UUID eventId,

        int eventVersion,

        Instant occurredAt,

        String userId,

        String email,

        String role

) implements DomainEvent {

    public UserRegisteredEvent {
        if (eventId == null) {
            throw new IllegalArgumentException("Event ID is required");
        }

        if (eventVersion < 1) {
            throw new IllegalArgumentException("Event version must be positive");
        }

        if (occurredAt == null) {
            throw new IllegalArgumentException("Event occurrence time is required");
        }

        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("User ID is required");
        }

        UUID.fromString(userId);
    }

    @Override
    public String eventType() {
        return "USER_REGISTERED";
    }

    @Override
    public UUID aggregateId() {
        return UUID.fromString(userId);
    }

    @Override
    public String aggregateType() {
        return "USER";
    }
}
