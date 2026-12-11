package com.pm.providerservice.api.dto.response;

import com.pm.providerservice.domain.SkillAssessmentStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record OwnerSkillAssessmentResponse(

        UUID id,

        UUID previousAssessmentId,

        List<String> assessedSkills,

        List<UUID> providerSkillIds,

        List<UUID> evidenceMediaIds,

        SkillAssessmentStatus status,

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
