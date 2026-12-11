package com.pm.notificationservice.domain.repository;

import com.pm.notificationservice.domain.model.PasswordResetEmailDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface PasswordResetEmailDeliveryRepository
        extends JpaRepository<PasswordResetEmailDelivery, UUID> {

    @Query(
            value = """
                    SELECT event_id
                    FROM password_reset_email_deliveries
                    WHERE status = 'PENDING'
                      AND next_attempt_at <= :now
                    ORDER BY created_at ASC
                    LIMIT :batchSize
                    FOR UPDATE SKIP LOCKED
                    """,
            nativeQuery = true
    )
    List<UUID> claimPendingIds(
            @Param("now") Instant now,
            @Param("batchSize") int batchSize
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(
            value = """
                    UPDATE password_reset_email_deliveries
                    SET status = CASE
                            WHEN attempt_count >= :maxAttempts
                                THEN 'FAILED'
                            ELSE 'PENDING'
                        END,
                        claimed_at = NULL,
                        next_attempt_at = :now,
                        encrypted_token = CASE
                            WHEN attempt_count >= :maxAttempts
                                THEN NULL
                            ELSE encrypted_token
                        END,
                        last_error = CASE
                            WHEN attempt_count >= :maxAttempts
                                THEN 'Maximum delivery attempts reached after interrupted processing.'
                            ELSE 'Previous delivery attempt was interrupted.'
                        END
                    WHERE status = 'PROCESSING'
                      AND claimed_at < :cutoff
                    """,
            nativeQuery = true
    )
    int recoverStaleClaims(
            @Param("cutoff") Instant cutoff,
            @Param("now") Instant now,
            @Param("maxAttempts") int maxAttempts
    );
}
