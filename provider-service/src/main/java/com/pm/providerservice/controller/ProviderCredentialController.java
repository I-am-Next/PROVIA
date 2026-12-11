package com.pm.providerservice.controller;

import com.pm.providerservice.api.dto.request.CreateCertificationRequest;
import com.pm.providerservice.api.dto.request.CreateQualificationRequest;
import com.pm.providerservice.api.dto.request.UpdateCertificationRequest;
import com.pm.providerservice.api.dto.request.UpdateQualificationRequest;
import com.pm.providerservice.api.dto.response.OwnerCertificationResponse;
import com.pm.providerservice.api.dto.response.OwnerQualificationResponse;
import com.pm.providerservice.application.service.ProviderCredentialService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/providers/profile")
public class ProviderCredentialController {

    private final ProviderCredentialService credentialService;

    public ProviderCredentialController(
            ProviderCredentialService credentialService
    ) {
        this.credentialService = credentialService;
    }

    @PostMapping("/qualifications")
    public ResponseEntity<OwnerQualificationResponse> createQualification(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateQualificationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(credentialService.createQualification(jwt, request));
    }

    @GetMapping("/qualifications")
    public ResponseEntity<List<OwnerQualificationResponse>> getMyQualifications(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(
                credentialService.getMyQualifications(jwt)
        );
    }

    @PutMapping("/qualifications/{qualificationId}")
    public ResponseEntity<OwnerQualificationResponse> updateQualification(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID qualificationId,
            @Valid @RequestBody UpdateQualificationRequest request
    ) {
        return ResponseEntity.ok(
                credentialService.updateQualification(
                        jwt,
                        qualificationId,
                        request
                )
        );
    }

    @DeleteMapping("/qualifications/{qualificationId}")
    public ResponseEntity<Void> deleteQualification(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID qualificationId
    ) {
        credentialService.deleteQualification(jwt, qualificationId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/certifications")
    public ResponseEntity<OwnerCertificationResponse> createCertification(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateCertificationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(credentialService.createCertification(jwt, request));
    }

    @GetMapping("/certifications")
    public ResponseEntity<List<OwnerCertificationResponse>> getMyCertifications(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(
                credentialService.getMyCertifications(jwt)
        );
    }

    @PutMapping("/certifications/{certificationId}")
    public ResponseEntity<OwnerCertificationResponse> updateCertification(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID certificationId,
            @Valid @RequestBody UpdateCertificationRequest request
    ) {
        return ResponseEntity.ok(
                credentialService.updateCertification(
                        jwt,
                        certificationId,
                        request
                )
        );
    }

    @DeleteMapping("/certifications/{certificationId}")
    public ResponseEntity<Void> deleteCertification(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID certificationId
    ) {
        credentialService.deleteCertification(jwt, certificationId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/public/{providerId}/qualifications")
    public ResponseEntity<List<com.pm.providerservice.api.dto.response.PublicQualificationResponse>>
    getPublicQualifications(
            @PathVariable UUID providerId
    ) {
        return ResponseEntity.ok(
                credentialService.getPublicQualifications(providerId)
        );
    }

    @GetMapping("/public/{providerId}/certifications")
    public ResponseEntity<List<com.pm.providerservice.api.dto.response.PublicCertificationResponse>>
    getPublicCertifications(
            @PathVariable UUID providerId
    ) {
        return ResponseEntity.ok(
                credentialService.getPublicCertifications(providerId)
        );
    }
}