package com.pm.contracts.provider;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record ProviderIdentityVerificationUpdatedEvent(

        UUID eventId,

        int eventVersion,

        Instant occurredAt,

        UUID providerId,

        UUID verificationId,

        ProviderIdentityVerificationStatus verificationStatus,

        Instant submittedAt,

        Instant reviewedAt,

        String reviewedBy,

        long stateVersion

) implements DomainEvent {

    @Override
    public String eventType() {
        return "PROVIDER_IDENTITY_VERIFICATION_UPDATED";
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