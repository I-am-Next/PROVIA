package com.pm.providerservice.api.dto.response;

import java.time.Instant;

public record ProviderAvailabilityResponse(
        boolean acceptingBookings,
        Instant updatedAt
) {
}
