package com.pm.providerservice.application.service;

import com.pm.providerservice.api.dto.*;
import com.pm.providerservice.api.dto.request.UpdateProviderAvailabilityRequest;
import com.pm.providerservice.api.dto.response.ProviderAvailabilityResponse;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.UUID;

public interface ProviderProfileService {

    OwnerProviderProfileResponse getMyProfile(Jwt jwt);

    OwnerProviderProfileResponse createMyProfile(
            Jwt jwt,
            ProviderProfileCreateRequest request
    );

    OwnerProviderProfileResponse updateMyProfile(
            Jwt jwt,
            ProviderProfileUpdateRequest request
    );

    OwnerProviderProfileResponse updateProfileDetails(
            Jwt jwt,
            ProviderProfileDetailsUpdateRequest request
    );

    OwnerProviderProfileResponse updateProfilePhoto(
            Jwt jwt,
            UUID mediaId
    );

    List<PublicProviderProfileResponse> getPublicProvidersByCategory(
            String category
    );

    PublicProviderProfileResponse getProvider(UUID id);

    MediaGalleryResponse getPublicPortfolio(
            UUID providerProfileId,
            int page,
            int size
    );

    OwnerProviderProfileResponse updateIdentity(
            Jwt jwt,
            ProviderIdentityUpdateRequest request
    );

    ProviderReviewsResponse getPublicReviews(
            UUID providerProfileId,
            int page,
            int size
    );

    ProviderAvailabilityResponse getMyAvailability(Jwt jwt);

    ProviderAvailabilityResponse updateMyAvailability(
            Jwt jwt,
            UpdateProviderAvailabilityRequest request
    );
}
