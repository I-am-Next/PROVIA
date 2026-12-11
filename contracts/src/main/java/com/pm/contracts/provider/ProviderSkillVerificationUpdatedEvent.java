package com.pm.contracts.provider;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record ProviderSkillVerificationUpdatedEvent(
        UUID eventId,
        int eventVersion,
        Instant occurredAt,
        UUID verificationId,
        UUID providerId,
        UUID skillId,
        UUID currentAssessmentId,
        SkillVerificationStatus verificationStatus,
        Instant verifiedAt,
        Instant expiresAt,
        long stateVersion
) implements DomainEvent {

    @Override
    public String eventType() {
        return "PROVIDER_SKILL_VERIFICATION_UPDATED";
    }

    @Override
    public UUID aggregateId() {
        return verificationId;
    }

    @Override
    public String aggregateType() {
        return "PROVIDER_SKILL_VERIFICATION";
    }
}