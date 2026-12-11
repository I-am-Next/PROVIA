package com.pm.contracts.provider;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record ProviderAccountStatusUpdatedEvent(
        UUID eventId,
        int eventVersion,
        Instant occurredAt,
        UUID providerId,
        boolean accountActive,
        boolean acceptingBookings,
        String reason,
        String changedBy,
        long stateVersion
) implements DomainEvent {

    @Override
    public String eventType() {
        return "PROVIDER_ACCOUNT_STATUS_UPDATED";
    }

    @Override
    public UUID aggregateId() {
        return providerId;
    }

    @Override
    public String aggregateType() {
        return "PROVIDER";
    }
}