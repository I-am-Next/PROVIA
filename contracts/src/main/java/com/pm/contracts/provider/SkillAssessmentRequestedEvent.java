package com.pm.contracts.provider;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SkillAssessmentRequestedEvent(
        UUID eventId,
        int eventVersion,
        Instant occurredAt,
        UUID assessmentId,
        UUID providerId,
        String providerAuthUserId,
        String assessmentType,
        List<String> assessedSkills,
        List<UUID> providerSkillIds
) implements DomainEvent {

    public SkillAssessmentRequestedEvent(
            UUID eventId,
            int eventVersion,
            Instant occurredAt,
            UUID assessmentId,
            UUID providerId,
            String providerAuthUserId,
            String assessmentType,
            List<String> assessedSkills
    ) {
        this(
                eventId,
                eventVersion,
                occurredAt,
                assessmentId,
                providerId,
                providerAuthUserId,
                assessmentType,
                assessedSkills,
                List.of()
        );
    }

    @Override
    public String eventType() {
        return "SKILL_ASSESSMENT_REQUESTED";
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