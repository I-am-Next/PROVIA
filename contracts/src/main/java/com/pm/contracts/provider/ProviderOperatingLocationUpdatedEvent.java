package com.pm.contracts.provider;

import com.pm.contracts.common.DomainEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProviderOperatingLocationUpdatedEvent(
        UUID eventId,
        int eventVersion,
        Instant occurredAt,
        UUID providerId,
        String addressLine1,
        String addressLine2,
        String city,
        String state,
        String country,
        String countryCode,
        String postalCode,
        String landmark,
        BigDecimal latitude,
        BigDecimal longitude
) implements DomainEvent {

    @Override
    public String eventType() {
        return "PROVIDER_OPERATING_LOCATION_UPDATED";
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