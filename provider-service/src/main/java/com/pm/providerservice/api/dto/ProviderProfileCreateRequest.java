package com.pm.providerservice.api.dto;

import com.pm.providerservice.domain.ProviderType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProviderProfileCreateRequest(

        @NotNull(message = "Provider type is required")
        ProviderType providerType,

        @Size(max = 100, message = "First name must not exceed 100 characters")
        String firstName,

        @Size(max = 100, message = "Last name must not exceed 100 characters")
        String lastName,

        @Size(max = 255, message = "Display name must not exceed 255 characters")
        String displayName,

        @Size(max = 255, message = "Business name must not exceed 255 characters")
        String businessName,

        @NotBlank(message = "Category is required")
        String category

) {

        /**
         * Backward-compatible constructor for existing business registrations.
         */
        public ProviderProfileCreateRequest(
                String businessName,
                String category
        ) {
                this(
                        ProviderType.BUSINESS,
                        null,
                        null,
                        businessName,
                        businessName,
                        category
                );
        }
}
