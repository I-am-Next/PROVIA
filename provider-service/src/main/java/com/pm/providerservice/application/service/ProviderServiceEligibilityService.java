package com.pm.providerservice.application.service;

import com.pm.providerservice.api.dto.response.ProviderServiceEligibilityResponse;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

public interface ProviderServiceEligibilityService {

    ProviderServiceEligibilityResponse checkEligibility(
            Jwt jwt,
            UUID serviceItemId
    );

    ProviderServiceEligibilityResponse checkEligibility(
            UUID providerProfileId,
            UUID serviceItemId
    );
}
