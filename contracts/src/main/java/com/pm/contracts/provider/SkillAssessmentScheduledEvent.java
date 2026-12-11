package com.pm.contracts.provider;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record SkillAssessmentScheduledEvent(

        UUID eventId,
        int eventVersion,
        Instant occurredAt,

        UUID assessmentId,
        UUID providerId,
        String providerAuthUserId,

        String assessorUserId,
        Instant scheduledAt

) implements DomainEvent {

    @Override
    public String eventType() {
        return "SKILL_ASSESSMENT_SCHEDULED";
    }

    @Override
    public UUID aggregateId() {
        return assessmentId;
    }

    @Override
    public String aggregateType() {
        return "SKILL_ASSESSMENT";
    }
}