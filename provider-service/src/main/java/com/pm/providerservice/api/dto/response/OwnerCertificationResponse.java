package com.pm.providerservice.api.dto.response;

import com.pm.providerservice.domain.CredentialVerificationStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record OwnerCertificationResponse(
        UUID id,
        String name,
        String issuingOrganization,
        String certificateNumber,
        LocalDate dateIssued,
        LocalDate expiryDate,
        UUID evidenceMediaId,
        CredentialVerificationStatus verificationStatus,
        Instant createdAt,
        Instant updatedAt
) {
}