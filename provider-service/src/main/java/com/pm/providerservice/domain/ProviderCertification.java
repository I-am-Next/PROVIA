package com.pm.providerservice.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "provider_certifications",
        indexes = {
                @Index(
                        name = "idx_provider_certifications_provider_profile_id",
                        columnList = "provider_profile_id"
                )
        }
)
public class ProviderCertification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provider_profile_id", nullable = false)
    private ProviderProfile providerProfile;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(name = "issuing_organization", nullable = false, length = 255)
    private String issuingOrganization;

    @Column(name = "certificate_number", length = 150)
    private String certificateNumber;

    @Column(name = "date_issued")
    private LocalDate dateIssued;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "evidence_media_id")
    private UUID evidenceMediaId;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 30)
    private CredentialVerificationStatus verificationStatus;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProviderCertification() {
        // JPA
    }

    public ProviderCertification(
            ProviderProfile providerProfile,
            String name,
            String issuingOrganization,
            String certificateNumber,
            LocalDate dateIssued,
            LocalDate expiryDate,
            UUID evidenceMediaId
    ) {
        this.providerProfile = providerProfile;
        this.name = name;
        this.issuingOrganization = issuingOrganization;
        this.certificateNumber = certificateNumber;
        this.dateIssued = dateIssued;
        this.expiryDate = expiryDate;
        this.evidenceMediaId = evidenceMediaId;
        this.verificationStatus = determineInitialStatus(evidenceMediaId);
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void updateDetails(
            String name,
            String issuingOrganization,
            String certificateNumber,
            LocalDate dateIssued,
            LocalDate expiryDate,
            UUID evidenceMediaId
    ) {
        this.name = name;
        this.issuingOrganization = issuingOrganization;
        this.certificateNumber = certificateNumber;
        this.dateIssued = dateIssued;
        this.expiryDate = expiryDate;
        this.evidenceMediaId = evidenceMediaId;

        resetVerificationStatus();
        this.updatedAt = Instant.now();
    }

    public void markVerified() {
        requireEvidence();
        this.verificationStatus = CredentialVerificationStatus.VERIFIED;
        this.updatedAt = Instant.now();
    }

    public void reject() {
        requireEvidence();
        this.verificationStatus = CredentialVerificationStatus.REJECTED;
        this.updatedAt = Instant.now();
    }

    private void resetVerificationStatus() {
        this.verificationStatus = determineInitialStatus(evidenceMediaId);
    }

    private CredentialVerificationStatus determineInitialStatus(
            UUID evidenceMediaId
    ) {
        return evidenceMediaId == null
                ? CredentialVerificationStatus.NOT_SUBMITTED
                : CredentialVerificationStatus.PENDING;
    }

    private void requireEvidence() {
        if (evidenceMediaId == null) {
            throw new IllegalStateException(
                    "Credential evidence is required for verification"
            );
        }
    }

    public UUID getId() {
        return id;
    }

    public ProviderProfile getProviderProfile() {
        return providerProfile;
    }

    public String getName() {
        return name;
    }

    public String getIssuingOrganization() {
        return issuingOrganization;
    }

    public String getCertificateNumber() {
        return certificateNumber;
    }

    public LocalDate getDateIssued() {
        return dateIssued;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public UUID getEvidenceMediaId() {
        return evidenceMediaId;
    }

    public CredentialVerificationStatus getVerificationStatus() {
        return verificationStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public boolean isExpired(LocalDate currentDate) {
        return expiryDate != null && expiryDate.isBefore(currentDate);
    }
}