package com.pm.notificationservice.domain.repository;

import com.pm.notificationservice.domain.model.UserEmailVerificationDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface UserEmailVerificationDeliveryRepository
        extends JpaRepository<UserEmailVerificationDelivery, UUID> {

    @Query(
            value = """
                    SELECT event_id
                    FROM user_email_verification_deliveries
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
                    UPDATE user_email_verification_deliveries
                    SET status = 'PENDING',
                        claimed_at = NULL
                    WHERE status = 'PROCESSING'
                      AND claimed_at < :cutoff
                    """,
            nativeQuery = true
    )
    int recoverStaleClaims(@Param("cutoff") Instant cutoff);
}