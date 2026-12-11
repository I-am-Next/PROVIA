package com.pm.contracts.provider;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record SkillAssessmentStartedEvent(

        UUID eventId,
        int eventVersion,
        Instant occurredAt,

        UUID assessmentId,
        UUID providerId,
        String providerAuthUserId,

        String assessorUserId

) implements DomainEvent {

    @Override
    public String eventType() {
        return "SKILL_ASSESSMENT_STARTED";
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