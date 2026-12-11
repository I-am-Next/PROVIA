package com.pm.providerservice.controller;

import com.pm.providerservice.api.dto.*;
import com.pm.providerservice.api.dto.request.UpdateProviderAvailabilityRequest;
import com.pm.providerservice.api.dto.response.ProviderAvailabilityResponse;
import com.pm.providerservice.application.service.ProviderProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/providers/profile")
public class ProviderProfileController {

    private final ProviderProfileService providerProfileService;

    public ProviderProfileController(
            ProviderProfileService providerProfileService
    ) {
        this.providerProfileService = providerProfileService;
    }

    @PostMapping
    public ResponseEntity<OwnerProviderProfileResponse> createMyProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ProviderProfileCreateRequest request
    ) {
        return ResponseEntity.ok(
                providerProfileService.createMyProfile(jwt, request)
        );
    }

    @GetMapping
    public ResponseEntity<OwnerProviderProfileResponse> getMyProfile(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(
                providerProfileService.getMyProfile(jwt)
        );
    }

    @PutMapping
    public ResponseEntity<OwnerProviderProfileResponse> updateMyProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ProviderProfileUpdateRequest request
    ) {
        return ResponseEntity.ok(
                providerProfileService.updateMyProfile(jwt, request)
        );
    }

    @PatchMapping("/details")
    public ResponseEntity<OwnerProviderProfileResponse> updateProfileDetails(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ProviderProfileDetailsUpdateRequest request
    ) {
        return ResponseEntity.ok(
                providerProfileService.updateProfileDetails(jwt, request)
        );
    }

    @PatchMapping("/identity")
    public ResponseEntity<OwnerProviderProfileResponse> updateIdentity(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ProviderIdentityUpdateRequest request
    ) {
        return ResponseEntity.ok(
                providerProfileService.updateIdentity(jwt, request)
        );
    }

    @PutMapping("/photo")
    public ResponseEntity<OwnerProviderProfileResponse> updateProfilePhoto(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam UUID mediaId
    ) {
        return ResponseEntity.ok(
                providerProfileService.updateProfilePhoto(jwt, mediaId)
        );
    }

    @GetMapping("/public")
    public ResponseEntity<List<PublicProviderProfileResponse>>
    getPublicProvidersByCategory(
            @RequestParam(required = false) String category
    ) {
        return ResponseEntity.ok(
                providerProfileService.getPublicProvidersByCategory(category)
        );
    }

    @GetMapping("/public/{id}")
    public ResponseEntity<PublicProviderProfileResponse> getProvider(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(
                providerProfileService.getProvider(id)
        );
    }

    @GetMapping("/public/{id}/portfolio")
    public ResponseEntity<MediaGalleryResponse> getPublicPortfolio(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "24") int size
    ) {
        return ResponseEntity.ok(
                providerProfileService.getPublicPortfolio(
                        id,
                        page,
                        size
                )
        );
    }

    @GetMapping("/public/{id}/reviews")
    public ResponseEntity<ProviderReviewsResponse> getPublicReviews(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(
                providerProfileService.getPublicReviews(
                        id,
                        page,
                        size
                )
        );
    }

    @GetMapping("/availability")
    public ResponseEntity<ProviderAvailabilityResponse> getMyAvailability(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(
                providerProfileService.getMyAvailability(jwt)
        );
    }

    @PatchMapping("/availability")
    public ResponseEntity<ProviderAvailabilityResponse> updateMyAvailability(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateProviderAvailabilityRequest request
    ) {
        return ResponseEntity.ok(
                providerProfileService.updateMyAvailability(
                        jwt,
                        request
                )
        );
    }



}
