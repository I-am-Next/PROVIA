package com.pm.providerservice.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record UpdateQualificationRequest(

        @NotBlank(message = "Qualification title is required")
        @Size(max = 255, message = "Qualification title cannot exceed 255 characters")
        String title,

        @NotBlank(message = "Institution is required")
        @Size(max = 255, message = "Institution cannot exceed 255 characters")
        String institution,

        @Size(max = 255, message = "Field of study cannot exceed 255 characters")
        String fieldOfStudy,

        @PastOrPresent(message = "Date awarded cannot be in the future")
        LocalDate dateAwarded,

        UUID evidenceMediaId
) {
}