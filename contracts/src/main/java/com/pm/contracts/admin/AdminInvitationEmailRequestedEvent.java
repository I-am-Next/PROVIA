package com.pm.contracts.admin;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record AdminInvitationEmailRequestedEvent(
        UUID eventId,
        int eventVersion,
        Instant occurredAt,
        UUID aggregateId,
        String recipientEmail,
        String recipientName,
        Instant expiresAt,
        String encryptedToken
) implements DomainEvent {

    @Override
    public String eventType() {
        return "ADMIN_INVITATION_EMAIL_REQUESTED";
    }

    @Override
    public String aggregateType() {
        return "ADMIN_INVITATION";
    }
}
