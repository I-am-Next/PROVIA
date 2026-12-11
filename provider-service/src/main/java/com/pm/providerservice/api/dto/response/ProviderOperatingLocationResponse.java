package com.pm.providerservice.api.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProviderOperatingLocationResponse(

        UUID id,

        String addressLine1,

        String addressLine2,

        String city,

        String state,

        String country,

        String countryCode,

        String postalCode,

        String landmark,

        BigDecimal latitude,

        BigDecimal longitude,

        Instant createdAt,

        Instant updatedAt

) {
}