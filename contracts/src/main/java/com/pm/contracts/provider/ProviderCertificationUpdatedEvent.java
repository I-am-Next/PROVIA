package com.pm.contracts.provider;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ProviderCertificationUpdatedEvent(

        UUID eventId,
        int eventVersion,
        Instant occurredAt,

        UUID certificationId,
        UUID providerId,

        String name,
        String issuingOrganization,
        String certificateNumber,
        LocalDate dateIssued,
        LocalDate expiryDate,

        UUID evidenceMediaId,
        String verificationStatus

) implements DomainEvent {

    @Override
    public String eventType() {
        return "PROVIDER_CERTIFICATION_UPDATED";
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