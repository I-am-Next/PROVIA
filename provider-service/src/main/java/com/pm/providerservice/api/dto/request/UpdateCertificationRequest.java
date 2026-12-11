package com.pm.providerservice.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record UpdateCertificationRequest(

        @NotBlank(message = "Certification name is required")
        @Size(max = 255, message = "Certification name cannot exceed 255 characters")
        String name,

        @NotBlank(message = "Issuing organization is required")
        @Size(max = 255, message = "Issuing organization cannot exceed 255 characters")
        String issuingOrganization,

        @Size(max = 150, message = "Certificate number cannot exceed 150 characters")
        String certificateNumber,

        @PastOrPresent(message = "Date issued cannot be in the future")
        LocalDate dateIssued,

        LocalDate expiryDate,

        UUID evidenceMediaId
) {
}