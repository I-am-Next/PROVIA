package com.pm.providerservice.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record ProviderProfileDetailsUpdateRequest(

        @Size(
                max = 2000,
                message = "Professional biography must not exceed 2000 characters"
        )
        String description,

        @Min(
                value = 0,
                message = "Years of experience cannot be negative"
        )
        @Max(
                value = 60,
                message = "Years of experience cannot exceed 60"
        )
        Integer yearsOfExperience,

        @Size(
                max = 20,
                message = "Phone number must not exceed 20 characters"
        )
        String phone

) {
}
