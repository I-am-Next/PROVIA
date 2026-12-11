package com.pm.providerservice.application.service;

import com.pm.providerservice.api.dto.request.ReviewProviderVerificationRequest;
import com.pm.providerservice.api.dto.request.SubmitProviderVerificationRequest;
import com.pm.providerservice.api.dto.response.ProviderVerificationResponse;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.UUID;

public interface ProviderVerificationService {

    ProviderVerificationResponse submit(
            Jwt jwt,
            SubmitProviderVerificationRequest request
    );

    ProviderVerificationResponse getMyVerification(Jwt jwt);

    List<ProviderVerificationResponse> getPendingVerifications();

    ProviderVerificationResponse getVerification(UUID verificationId);

    ProviderVerificationResponse approve(
            Jwt reviewer,
            UUID verificationId,
            ReviewProviderVerificationRequest request
    );

    ProviderVerificationResponse reject(
            Jwt reviewer,
            UUID verificationId,
            ReviewProviderVerificationRequest request
    );

    ProviderVerificationResponse requestResubmission(
            Jwt reviewer,
            UUID verificationId,
            ReviewProviderVerificationRequest request
    );

    ProviderVerificationResponse suspend(
            Jwt reviewer,
            UUID verificationId,
            ReviewProviderVerificationRequest request
    );

    ProviderVerificationResponse reinstate(
            Jwt reviewer,
            UUID verificationId,
            ReviewProviderVerificationRequest request
    );

    List<ProviderVerificationResponse> getVerificationHistory(
            UUID providerProfileId
    );
}