package com.pm.providerservice.controller;

import com.pm.providerservice.api.dto.request.UpdateOperatingLocationRequest;
import com.pm.providerservice.api.dto.response.ProviderOperatingLocationResponse;
import com.pm.providerservice.application.service.ProviderOperatingLocationService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/providers/profile/operating-location")
public class ProviderOperatingLocationController {

    private final ProviderOperatingLocationService operatingLocationService;

    public ProviderOperatingLocationController(
            ProviderOperatingLocationService operatingLocationService
    ) {
        this.operatingLocationService = operatingLocationService;
    }

    @GetMapping
    public ResponseEntity<ProviderOperatingLocationResponse>
    getMyOperatingLocation(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(
                operatingLocationService.getMyOperatingLocation(jwt)
        );
    }

    @PutMapping
    public ResponseEntity<ProviderOperatingLocationResponse>
    updateMyOperatingLocation(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateOperatingLocationRequest request
    ) {
        return ResponseEntity.ok(
                operatingLocationService.updateMyOperatingLocation(
                        jwt,
                        request
                )
        );
    }

    @GetMapping("/{providerProfileId}")
    public ResponseEntity<ProviderOperatingLocationResponse>
    getPublicOperatingLocation(
            @PathVariable UUID providerProfileId
    ) {
        return ResponseEntity.ok(
                operatingLocationService.getPublicOperatingLocation(
                        providerProfileId
                )
        );
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteMyOperatingLocation(
            @AuthenticationPrincipal Jwt jwt
    ) {
        operatingLocationService.deleteMyOperatingLocation(jwt);

        return ResponseEntity.noContent().build();
    }
}