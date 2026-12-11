package com.pm.contracts.provider;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record ProviderQualificationDeletedEvent(

        UUID eventId,
        int eventVersion,
        Instant occurredAt,

        UUID qualificationId,
        UUID providerId

) implements DomainEvent {

    @Override
    public String eventType() {
        return "PROVIDER_QUALIFICATION_DELETED";
    }

    @Override
    public UUID aggregateId() {
        return qualificationId;
    }

    @Override
    public String aggregateType() {
        return "PROVIDER_CREDENTIAL";
    }
}