package com.pm.providerservice.api.dto.response;

import com.pm.providerservice.domain.SkillAssessmentOutcome;
import com.pm.providerservice.domain.SkillAssessmentStatus;
import com.pm.providerservice.domain.SkillAssessmentType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AdminSkillAssessmentResponse(

        UUID id,

        UUID providerProfileId,

        String providerAuthUserId,

        String providerDisplayName,

        UUID previousAssessmentId,

        SkillAssessmentType assessmentType,

        List<String> assessedSkills,

        List<UUID> evidenceMediaIds,

        SkillAssessmentStatus status,

        SkillAssessmentOutcome outcome,

        String assessorUserId,

        Instant scheduledAt,

        Instant startedAt,

        Instant completedAt,

        String assessmentNotes,

        LocalDate reassessmentDueDate,

        Instant createdAt,

        Instant updatedAt
) {
}