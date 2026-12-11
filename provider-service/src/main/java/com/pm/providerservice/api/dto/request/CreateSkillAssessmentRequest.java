package com.pm.providerservice.api.dto.request;

import com.pm.providerservice.domain.SkillAssessmentType;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreateSkillAssessmentRequest(

        @NotNull(message = "Assessment type is required")
        SkillAssessmentType assessmentType,

        @NotEmpty(message = "Select at least one registered provider skill")
        @Size(max = 30, message = "Maximum of 30 skills allowed")
        List<
                @NotNull(message = "Provider skill ID cannot be null")
                        UUID
                > providerSkillIds

) {
}