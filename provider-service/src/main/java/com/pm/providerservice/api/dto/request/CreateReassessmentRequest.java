package com.pm.providerservice.api.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreateReassessmentRequest(

        @NotEmpty(message = "Select at least one registered provider skill")
        @Size(max = 30, message = "Maximum of 30 skills allowed")
        List<
                @NotNull(message = "Provider skill ID cannot be null")
                        UUID
                > providerSkillIds

) {
}