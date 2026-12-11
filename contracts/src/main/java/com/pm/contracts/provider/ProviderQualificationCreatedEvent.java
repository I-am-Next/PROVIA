package com.pm.contracts.provider;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ProviderQualificationCreatedEvent(

        UUID eventId,
        int eventVersion,
        Instant occurredAt,

        UUID qualificationId,
        UUID providerId,

        String title,
        String institution,
        String fieldOfStudy,
        LocalDate dateAwarded,

        UUID evidenceMediaId,
        String verificationStatus

) implements DomainEvent {

    @Override
    public String eventType() {
        return "PROVIDER_QUALIFICATION_CREATED";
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