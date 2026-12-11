package com.pm.contracts.admin;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record AdminInvitationRevokedEvent(
        UUID eventId,
        int eventVersion,
        Instant occurredAt,
        UUID aggregateId
) implements DomainEvent {

    @Override
    public String eventType() {
        return "ADMIN_INVITATION_REVOKED";
    }

    @Override
    public String aggregateType() {
        return "ADMIN_INVITATION";
    }
}