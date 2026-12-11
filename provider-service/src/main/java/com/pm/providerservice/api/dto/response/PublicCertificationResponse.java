package com.pm.providerservice.api.dto.response;

import java.time.LocalDate;
import java.util.UUID;

public record PublicCertificationResponse(
        UUID id,
        String name,
        String issuingOrganization,
        LocalDate dateIssued,
        LocalDate expiryDate,
        boolean expired
) {
}