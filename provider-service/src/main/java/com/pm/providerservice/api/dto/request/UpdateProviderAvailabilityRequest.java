package com.pm.providerservice.api.dto.request;

import jakarta.validation.constraints.NotNull;

public record UpdateProviderAvailabilityRequest(

        @NotNull(message = "acceptingBookings is required")
        Boolean acceptingBookings

) {
}
