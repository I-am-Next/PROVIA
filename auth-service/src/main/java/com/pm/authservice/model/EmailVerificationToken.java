package com.pm.authservice.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "email_verification_tokens",
        indexes = {
                @Index(
                        name = "idx_email_verification_user",
                        columnList = "user_id"
                ),
                @Index(
                        name = "idx_email_verification_expiry",
                        columnList = "expires_at"
                )
        }
)
public class EmailVerificationToken {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected EmailVerificationToken() {
    }

    private EmailVerificationToken(
            UUID id,
            UUID userId,
            String tokenHash,
            Instant expiresAt,
            Instant createdAt
    ) {
        this.id = id;
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.createdAt = createdAt;
    }

    public static EmailVerificationToken create(
            UUID userId,
            String tokenHash,
            Instant expiresAt
    ) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID is required.");
        }

        if (tokenHash == null || tokenHash.isBlank()) {
            throw new IllegalArgumentException("Token hash is required.");
        }

        if (expiresAt == null || !expiresAt.isAfter(Instant.now())) {
            throw new IllegalArgumentException(
                    "Token expiry must be in the future."
            );
        }

        return new EmailVerificationToken(
                UUID.randomUUID(),
                userId,
                tokenHash,
                expiresAt,
                Instant.now()
        );
    }

    public boolean isUsableAt(Instant now) {
        return consumedAt == null
                && revokedAt == null
                && expiresAt.isAfter(now);
    }

    public void consume(Instant now) {
        if (!isUsableAt(now)) {
            throw new IllegalStateException(
                    "Email verification token is no longer usable."
            );
        }

        this.consumedAt = now;
    }

    public void revoke(Instant now) {
        if (consumedAt == null && revokedAt == null) {
            this.revokedAt = now;
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getConsumedAt() {
        return consumedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}