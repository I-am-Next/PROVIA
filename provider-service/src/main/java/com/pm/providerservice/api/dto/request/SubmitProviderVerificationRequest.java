package com.pm.providerservice.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubmitProviderVerificationRequest(

        @NotBlank(message = "Identity document media ID is required")
        @Size(max = 255, message = "Identity document media ID is too long")
        String identityDocumentMediaId,

        @NotBlank(message = "Proof of address media ID is required")
        @Size(max = 255, message = "Proof of address media ID is too long")
        String proofOfAddressMediaId

) {
}