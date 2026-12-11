package com.pm.providerservice.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CompleteSkillAssessmentRequest(

        @NotBlank(message = "Assessment notes are required")
        @Size(max = 4000, message = "Notes cannot exceed 4000 characters")
        String assessmentNotes,

        List<UUID> evidenceMediaIds,

        LocalDate reassessmentDueDate
) {
}