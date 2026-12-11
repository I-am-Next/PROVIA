
package com.pm.providerservice.application.service;

import com.pm.providerservice.api.dto.request.UpdateOperatingLocationRequest;
import com.pm.providerservice.api.dto.response.ProviderOperatingLocationResponse;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

public interface ProviderOperatingLocationService {

    ProviderOperatingLocationResponse getMyOperatingLocation(Jwt jwt);

    ProviderOperatingLocationResponse getPublicOperatingLocation(
            UUID providerProfileId
    );

    ProviderOperatingLocationResponse updateMyOperatingLocation(
            Jwt jwt,
            UpdateOperatingLocationRequest request
    );

    void deleteMyOperatingLocation(Jwt jwt);
}
