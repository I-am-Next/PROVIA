package com.pm.contracts.provider;

import com.pm.contracts.common.DomainEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProviderServiceCreatedEvent(

        UUID eventId,

        int eventVersion,

        Instant occurredAt,

        UUID providerServiceId,

        UUID providerId,

        UUID serviceItemId,

        BigDecimal price,

        boolean active,

        String serviceMode

) implements DomainEvent {

    /**
     * Backward-compatible constructor for version 1 producers.
     * New producers should use the canonical constructor with
     * event version 2 and an explicit serviceMode.
     */
    public ProviderServiceCreatedEvent(
            UUID eventId,
            int eventVersion,
            Instant occurredAt,
            UUID providerServiceId,
            UUID providerId,
            UUID serviceItemId,
            BigDecimal price,
            boolean active
    ) {
        this(
                eventId,
                eventVersion,
                occurredAt,
                providerServiceId,
                providerId,
                serviceItemId,
                price,
                active,
                null
        );
    }

    @Override
    public String eventType() {
        return "PROVIDER_SERVICE_CREATED";
    }

    @Override
    public UUID aggregateId() {
        return providerServiceId;
    }

    @Override
    public String aggregateType() {
        return "PROVIDER_SERVICE";
    }
}
