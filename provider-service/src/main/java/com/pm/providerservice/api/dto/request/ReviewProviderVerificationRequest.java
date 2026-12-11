package com.pm.providerservice.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReviewProviderVerificationRequest(

        @NotBlank(message = "Review note is required")
        @Size(max = 2000, message = "Review note cannot exceed 2000 characters")
        String note

) {
}