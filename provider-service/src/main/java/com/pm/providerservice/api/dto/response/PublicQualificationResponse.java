package com.pm.providerservice.api.dto.response;

import java.time.LocalDate;
import java.util.UUID;

public record PublicQualificationResponse(
        UUID id,
        String title,
        String institution,
        String fieldOfStudy,
        LocalDate dateAwarded
) {
}