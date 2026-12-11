package com.pm.providerservice.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProviderAccountActionRequest(

        @NotBlank(message = "An action reason is required")
        @Size(
                min = 5,
                max = 1000,
                message = "The reason must contain between 5 and 1000 characters"
        )
        String reason

) {
    public String normalizedReason() {
        return reason.trim();
    }
}