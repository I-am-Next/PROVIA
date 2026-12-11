package com.pm.authservice.repository;

import com.pm.authservice.model.EmailVerificationToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface EmailVerificationTokenRepository
        extends JpaRepository<EmailVerificationToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT token
            FROM EmailVerificationToken token
            WHERE token.tokenHash = :tokenHash
              AND token.consumedAt IS NULL
              AND token.revokedAt IS NULL
            """)
    Optional<EmailVerificationToken> findUsableTokenForUpdate(
            @Param("tokenHash") String tokenHash
    );

    Optional<EmailVerificationToken>
    findFirstByUserIdOrderByCreatedAtDesc(UUID userId);

    @org.springframework.data.jpa.repository.Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Query("""
            UPDATE EmailVerificationToken token
            SET token.revokedAt = :revokedAt
            WHERE token.userId = :userId
              AND token.consumedAt IS NULL
              AND token.revokedAt IS NULL
            """)
    int revokeActiveTokens(
            @Param("userId") UUID userId,
            @Param("revokedAt") Instant revokedAt
    );
}