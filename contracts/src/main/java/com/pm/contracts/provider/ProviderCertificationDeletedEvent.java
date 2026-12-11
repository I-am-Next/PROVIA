package com.pm.contracts.provider;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record ProviderCertificationDeletedEvent(

        UUID eventId,
        int eventVersion,
        Instant occurredAt,

        UUID certificationId,
        UUID providerId

) implements DomainEvent {

    @Override
    public String eventType() {
        return "PROVIDER_CERTIFICATION_DELETED";
    }

    @Override
    public UUID aggregateId() {
        return certificationId;
    }

    @Override
    public String aggregateType() {
        return "PROVIDER_CREDENTIAL";
    }
}