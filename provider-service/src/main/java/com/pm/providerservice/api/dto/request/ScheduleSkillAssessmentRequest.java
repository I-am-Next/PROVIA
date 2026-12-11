package com.pm.providerservice.api.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record ScheduleSkillAssessmentRequest(

        @NotNull(message = "Scheduled date and time is required")
        @Future(message = "Assessment must be scheduled for a future date and time")
        Instant scheduledAt

) {
}