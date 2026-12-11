package com.pm.providerservice.api.dto.response;

import com.pm.providerservice.domain.CredentialVerificationStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record OwnerQualificationResponse(
        UUID id,
        String title,
        String institution,
        String fieldOfStudy,
        LocalDate dateAwarded,
        UUID evidenceMediaId,
        CredentialVerificationStatus verificationStatus,
        Instant createdAt,
        Instant updatedAt
) {
}