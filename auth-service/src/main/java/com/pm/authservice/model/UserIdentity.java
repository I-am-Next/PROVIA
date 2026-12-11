package com.pm.authservice.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
        name = "user_identities",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_user_identity_provider_subject",
                        columnNames = {"provider", "provider_subject"}
                ),
                @UniqueConstraint(
                        name = "uk_user_identity_user_provider",
                        columnNames = {"user_id", "provider"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_user_identity_user_id",
                        columnList = "user_id"
                )
        }
)
public class UserIdentity {

    @Id
    @Column(
            name = "id",
            nullable = false,
            updatable = false
    )
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_user_identity_user"
            )
    )
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "provider",
            nullable = false,
            length = 30
    )
    private IdentityProvider provider;

    @Column(
            name = "provider_subject",
            nullable = false,
            length = 255
    )
    private String providerSubject;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime createdAt;

    protected UserIdentity() {
    }

    private UserIdentity(
            UUID id,
            User user,
            IdentityProvider provider,
            String providerSubject
    ) {
        this.id = Objects.requireNonNull(
                id,
                "Identity ID is required"
        );

        this.user = Objects.requireNonNull(
                user,
                "User is required"
        );

        this.provider = Objects.requireNonNull(
                provider,
                "Identity provider is required"
        );

        if (providerSubject == null || providerSubject.isBlank()) {
            throw new IllegalArgumentException(
                    "Provider subject is required"
            );
        }

        this.providerSubject = providerSubject.trim();
    }

    public static UserIdentity linkGoogle(
            User user,
            String googleSubject
    ) {
        return new UserIdentity(
                UUID.randomUUID(),
                user,
                IdentityProvider.GOOGLE,
                googleSubject
        );
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public IdentityProvider getProvider() {
        return provider;
    }

    public String getProviderSubject() {
        return providerSubject;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}