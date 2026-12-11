package com.pm.providerservice.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "provider_account_status_history",
        indexes = {
                @Index(
                        name = "idx_provider_account_history_provider",
                        columnList = "provider_profile_id, changed_at"
                )
        }
)
public class ProviderAccountStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provider_profile_id", nullable = false)
    private ProviderProfile providerProfile;

    @Column(name = "account_active", nullable = false)
    private boolean accountActive;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Column(name = "changed_by", nullable = false, length = 64)
    private String changedBy;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    protected ProviderAccountStatusHistory() {
        // JPA
    }

    private ProviderAccountStatusHistory(
            ProviderProfile providerProfile,
            boolean accountActive,
            String reason,
            String changedBy
    ) {
        this.providerProfile = providerProfile;
        this.accountActive = accountActive;
        this.reason = reason;
        this.changedBy = changedBy;
        this.changedAt = Instant.now();
    }

    public static ProviderAccountStatusHistory record(
            ProviderProfile providerProfile,
            boolean accountActive,
            String reason,
            String changedBy
    ) {
        if (providerProfile == null) {
            throw new IllegalArgumentException(
                    "Provider profile is required"
            );
        }

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "Account status change reason is required"
            );
        }

        if (changedBy == null || changedBy.isBlank()) {
            throw new IllegalArgumentException(
                    "Administrator identity is required"
            );
        }

        return new ProviderAccountStatusHistory(
                providerProfile,
                accountActive,
                reason.trim(),
                changedBy.trim()
        );
    }

    public UUID getId() {
        return id;
    }

    public ProviderProfile getProviderProfile() {
        return providerProfile;
    }

    public boolean isAccountActive() {
        return accountActive;
    }

    public String getReason() {
        return reason;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public Instant getChangedAt() {
        return changedAt;
    }
}