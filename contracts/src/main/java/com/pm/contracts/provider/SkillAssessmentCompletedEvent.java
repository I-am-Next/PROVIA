package com.pm.contracts.provider;

import com.pm.contracts.common.DomainEvent;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record SkillAssessmentCompletedEvent(
        UUID eventId,
        int eventVersion,
        Instant occurredAt,
        UUID assessmentId,
        UUID providerId,
        String providerAuthUserId,
        String assessmentStatus,
        String outcome,
        String assessorUserId,
        List<String> assessedSkills,
        LocalDate reassessmentDueDate,
        List<UUID> providerSkillIds
) implements DomainEvent {

    public SkillAssessmentCompletedEvent(
            UUID eventId,
            int eventVersion,
            Instant occurredAt,
            UUID assessmentId,
            UUID providerId,
            String providerAuthUserId,
            String assessmentStatus,
            String outcome,
            String assessorUserId,
            List<String> assessedSkills,
            LocalDate reassessmentDueDate
    ) {
        this(
                eventId,
                eventVersion,
                occurredAt,
                assessmentId,
                providerId,
                providerAuthUserId,
                assessmentStatus,
                outcome,
                assessorUserId,
                assessedSkills,
                reassessmentDueDate,
                List.of()
        );
    }

    @Override
    public String eventType() {
        return "SKILL_ASSESSMENT_COMPLETED";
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