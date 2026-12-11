package com.pm.providerservice.api.dto;

import jakarta.validation.constraints.NotBlank;

public record ProviderProfileUpdateRequest(

        @NotBlank
        String businessName,

        @NotBlank
        String category

) {
}
