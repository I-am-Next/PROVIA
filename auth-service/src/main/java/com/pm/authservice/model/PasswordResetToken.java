package com.pm.authservice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "password_reset_tokens",
        indexes = {
                @Index(name = "idx_password_reset_user", columnList = "user_id"),
                @Index(name = "idx_password_reset_expiry", columnList = "expires_at")
        }
)
public class PasswordResetToken {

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

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    protected PasswordResetToken() {
    }

    private PasswordResetToken(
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
        this.attemptCount = 0;
    }

    public static PasswordResetToken create(
            UUID userId,
            String tokenHash,
            Instant expiresAt
    ) {
        if (userId == null || tokenHash == null || tokenHash.isBlank()
                || expiresAt == null) {
            throw new IllegalArgumentException(
                    "User, token hash and expiry are required."
            );
        }

        return new PasswordResetToken(
                UUID.randomUUID(),
                userId,
                tokenHash,
                expiresAt,
                Instant.now()
        );
    }

    public boolean isUsableAt(Instant now, int maximumAttempts) {
        return consumedAt == null
                && revokedAt == null
                && expiresAt.isAfter(now)
                && attemptCount < maximumAttempts;
    }

    public void recordFailedAttempt(int maximumAttempts, Instant now) {
        if (maximumAttempts < 1 || now == null) {
            throw new IllegalArgumentException("Invalid attempt limit or timestamp.");
        }

        if (attemptCount < Integer.MAX_VALUE) {
            attemptCount++;
        }

        if (attemptCount >= maximumAttempts) {
            revoke(now);
        }
    }

    public void consume(Instant now) {
        if (now == null) {
            throw new IllegalArgumentException("Consumption time is required.");
        }
        if (consumedAt != null || revokedAt != null || !expiresAt.isAfter(now)) {
            throw new IllegalStateException("Password reset token is not usable.");
        }

        consumedAt = now;
    }

    public void revoke(Instant now) {
        if (now == null) {
            throw new IllegalArgumentException("Revocation time is required.");
        }
        if (consumedAt == null && revokedAt == null) {
            revokedAt = now;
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

    public int getAttemptCount() {
        return attemptCount;
    }
}
