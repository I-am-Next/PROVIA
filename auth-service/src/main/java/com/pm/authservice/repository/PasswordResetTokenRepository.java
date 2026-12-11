
package com.pm.authservice.repository;

import com.pm.authservice.model.PasswordResetToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepository
        extends JpaRepository<PasswordResetToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT token
            FROM PasswordResetToken token
            WHERE token.tokenHash = :tokenHash
            """)
    Optional<PasswordResetToken> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );

    @Modifying
    @Query("""
            UPDATE PasswordResetToken token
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
