package com.pm.providerservice.controller;

import com.pm.providerservice.api.dto.request.ProviderAccountActionRequest;
import com.pm.providerservice.api.dto.request.ReviewProviderVerificationRequest;
import com.pm.providerservice.api.dto.response.AdminProviderPageResponse;
import com.pm.providerservice.api.dto.response.AdminProviderResponse;
import com.pm.providerservice.api.dto.response.ProviderAccountStatusHistoryResponse;
import com.pm.providerservice.api.dto.response.ProviderVerificationResponse;
import com.pm.providerservice.application.service.ProviderAdministrationService;
import com.pm.providerservice.application.service.ProviderVerificationService;
import com.pm.providerservice.domain.ProviderType;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/internal/admin")
public class InternalProviderAdministrationController {

    private final ProviderAdministrationService administrationService;
    private final ProviderVerificationService verificationService;

    public InternalProviderAdministrationController(
            ProviderAdministrationService administrationService,
            ProviderVerificationService verificationService
    ) {
        this.administrationService = administrationService;
        this.verificationService = verificationService;
    }

    @GetMapping("/providers")
    public ResponseEntity<AdminProviderPageResponse> getProviders(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean accountActive,
            @RequestParam(required = false) Boolean identityVerified,
            @RequestParam(required = false) ProviderType providerType,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        return ResponseEntity.ok(
                administrationService.getProviders(
                        q,
                        accountActive,
                        identityVerified,
                        providerType,
                        category,
                        page,
                        size,
                        sortBy,
                        direction
                )
        );
    }

    @GetMapping("/providers/{providerProfileId}")
    public ResponseEntity<AdminProviderResponse> getProvider(
            @PathVariable UUID providerProfileId
    ) {
        return ResponseEntity.ok(
                administrationService.getProvider(providerProfileId)
        );
    }

    @PatchMapping("/providers/{providerProfileId}/suspend")
    public ResponseEntity<AdminProviderResponse> suspendAccount(
            @PathVariable UUID providerProfileId,
            @RequestHeader("X-Admin-Account-Id") UUID adminAccountId,
            @Valid @RequestBody ProviderAccountActionRequest request
    ) {
        return ResponseEntity.ok(
                administrationService.suspendAccount(
                        providerProfileId,
                        adminAccountId,
                        request
                )
        );
    }

    @PatchMapping("/providers/{providerProfileId}/reactivate")
    public ResponseEntity<AdminProviderResponse> reactivateAccount(
            @PathVariable UUID providerProfileId,
            @RequestHeader("X-Admin-Account-Id") UUID adminAccountId,
            @Valid @RequestBody ProviderAccountActionRequest request
    ) {
        return ResponseEntity.ok(
                administrationService.reactivateAccount(
                        providerProfileId,
                        adminAccountId,
                        request
                )
        );
    }

    @GetMapping("/providers/{providerProfileId}/account-status-history")
    public ResponseEntity<List<ProviderAccountStatusHistoryResponse>>
    getAccountStatusHistory(
            @PathVariable UUID providerProfileId
    ) {
        return ResponseEntity.ok(
                administrationService.getAccountStatusHistory(providerProfileId)
        );
    }

    @GetMapping("/provider-verifications/pending")
    public ResponseEntity<List<ProviderVerificationResponse>>
    getPendingVerifications() {
        return ResponseEntity.ok(
                verificationService.getPendingVerifications()
        );
    }

    @PostMapping("/provider-verifications/{verificationId}/approve")
    public ResponseEntity<ProviderVerificationResponse> approve(
            @PathVariable UUID verificationId,
            @RequestHeader("X-Admin-Account-Id") UUID adminAccountId,
            @Valid @RequestBody ReviewProviderVerificationRequest request
    ) {
        return ResponseEntity.ok(
                verificationService.approve(
                        buildReviewer(adminAccountId),
                        verificationId,
                        request
                )
        );
    }

    @PostMapping("/provider-verifications/{verificationId}/reject")
    public ResponseEntity<ProviderVerificationResponse> reject(
            @PathVariable UUID verificationId,
            @RequestHeader("X-Admin-Account-Id") UUID adminAccountId,
            @Valid @RequestBody ReviewProviderVerificationRequest request
    ) {
        return ResponseEntity.ok(
                verificationService.reject(
                        buildReviewer(adminAccountId),
                        verificationId,
                        request
                )
        );
    }

    @PostMapping("/provider-verifications/{verificationId}/request-resubmission")
    public ResponseEntity<ProviderVerificationResponse> requestResubmission(
            @PathVariable UUID verificationId,
            @RequestHeader("X-Admin-Account-Id") UUID adminAccountId,
            @Valid @RequestBody ReviewProviderVerificationRequest request
    ) {
        return ResponseEntity.ok(
                verificationService.requestResubmission(
                        buildReviewer(adminAccountId),
                        verificationId,
                        request
                )
        );
    }

    @PostMapping("/provider-verifications/{verificationId}/suspend")
    public ResponseEntity<ProviderVerificationResponse> suspendVerification(
            @PathVariable UUID verificationId,
            @RequestHeader("X-Admin-Account-Id") UUID adminAccountId,
            @Valid @RequestBody ReviewProviderVerificationRequest request
    ) {
        return ResponseEntity.ok(
                verificationService.suspend(
                        buildReviewer(adminAccountId),
                        verificationId,
                        request
                )
        );
    }

    @PostMapping("/provider-verifications/{verificationId}/reinstate")
    public ResponseEntity<ProviderVerificationResponse> reinstateVerification(
            @PathVariable UUID verificationId,
            @RequestHeader("X-Admin-Account-Id") UUID adminAccountId,
            @Valid @RequestBody ReviewProviderVerificationRequest request
    ) {
        return ResponseEntity.ok(
                verificationService.reinstate(
                        buildReviewer(adminAccountId),
                        verificationId,
                        request
                )
        );
    }

    @GetMapping("/provider-verifications/{verificationId}")
    public ResponseEntity<ProviderVerificationResponse> getVerification(
            @PathVariable UUID verificationId
    ) {
        return ResponseEntity.ok(
                verificationService.getVerification(verificationId)
        );
    }

    @GetMapping("/providers/{providerProfileId}/verification-history")
    public ResponseEntity<List<ProviderVerificationResponse>>
    getVerificationHistory(
            @PathVariable UUID providerProfileId
    ) {
        return ResponseEntity.ok(
                verificationService.getVerificationHistory(providerProfileId)
        );
    }

    private Jwt buildReviewer(UUID adminAccountId) {
        return Jwt.withTokenValue("internal-admin")
                .header("alg", "none")
                .subject(adminAccountId.toString())
                .build();
    }
}