package com.pm.providerservice.controller;

import com.pm.providerservice.api.dto.request.ReviewProviderVerificationRequest;
import com.pm.providerservice.api.dto.request.SubmitProviderVerificationRequest;
import com.pm.providerservice.api.dto.response.ProviderVerificationResponse;
import com.pm.providerservice.application.service.ProviderVerificationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/providers/verification")
public class ProviderVerificationController {

    private final ProviderVerificationService verificationService;

    public ProviderVerificationController(
            ProviderVerificationService verificationService
    ) {
        this.verificationService = verificationService;
    }

    @PostMapping
    public ResponseEntity<ProviderVerificationResponse> submit(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody SubmitProviderVerificationRequest request
    ) {
        return ResponseEntity.ok(
                verificationService.submit(jwt, request)
        );
    }

    @GetMapping("/me")
    public ResponseEntity<ProviderVerificationResponse> getMyVerification(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(
                verificationService.getMyVerification(jwt)
        );
    }

    @GetMapping("/admin/pending")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ProviderVerificationResponse>>
    getPendingVerifications() {
        return ResponseEntity.ok(
                verificationService.getPendingVerifications()
        );
    }

    @PostMapping("/admin/{verificationId}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProviderVerificationResponse> approve(
            @AuthenticationPrincipal Jwt reviewer,
            @PathVariable UUID verificationId,
            @Valid @RequestBody ReviewProviderVerificationRequest request
    ) {
        return ResponseEntity.ok(
                verificationService.approve(
                        reviewer,
                        verificationId,
                        request
                )
        );
    }

    @PostMapping("/admin/{verificationId}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProviderVerificationResponse> reject(
            @AuthenticationPrincipal Jwt reviewer,
            @PathVariable UUID verificationId,
            @Valid @RequestBody ReviewProviderVerificationRequest request
    ) {
        return ResponseEntity.ok(
                verificationService.reject(
                        reviewer,
                        verificationId,
                        request
                )
        );
    }

    @PostMapping("/admin/{verificationId}/request-resubmission")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProviderVerificationResponse> requestResubmission(
            @AuthenticationPrincipal Jwt reviewer,
            @PathVariable UUID verificationId,
            @Valid @RequestBody ReviewProviderVerificationRequest request
    ) {
        return ResponseEntity.ok(
                verificationService.requestResubmission(
                        reviewer,
                        verificationId,
                        request
                )
        );
    }

    @PostMapping("/admin/{verificationId}/suspend")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProviderVerificationResponse> suspend(
            @AuthenticationPrincipal Jwt reviewer,
            @PathVariable UUID verificationId,
            @Valid @RequestBody ReviewProviderVerificationRequest request
    ) {
        return ResponseEntity.ok(
                verificationService.suspend(
                        reviewer,
                        verificationId,
                        request
                )
        );
    }

    @PostMapping("/admin/{verificationId}/reinstate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProviderVerificationResponse> reinstate(
            @AuthenticationPrincipal Jwt reviewer,
            @PathVariable UUID verificationId,
            @Valid @RequestBody ReviewProviderVerificationRequest request
    ) {
        return ResponseEntity.ok(
                verificationService.reinstate(
                        reviewer,
                        verificationId,
                        request
                )
        );
    }
}
