package com.pm.providerservice.api.dto.response;

import com.pm.providerservice.domain.ProviderVerification;
import com.pm.providerservice.domain.ProviderVerificationStatus;

import java.time.Instant;
import java.util.UUID;

public record ProviderVerificationResponse(

        UUID id,

        UUID providerProfileId,

        String identityDocumentMediaId,

        String proofOfAddressMediaId,

        ProviderVerificationStatus status,

        Instant submittedAt,

        Instant reviewedAt,

        String reviewedBy,

        String reviewNote

) {

    public static ProviderVerificationResponse from(
            ProviderVerification verification
    ) {
        return new ProviderVerificationResponse(
                verification.getId(),
                verification.getProviderProfile().getId(),
                verification.getIdentityDocumentMediaId(),
                verification.getProofOfAddressMediaId(),
                verification.getStatus(),
                verification.getSubmittedAt(),
                verification.getReviewedAt(),
                verification.getReviewedBy(),
                verification.getReviewNote()
        );
    }
}