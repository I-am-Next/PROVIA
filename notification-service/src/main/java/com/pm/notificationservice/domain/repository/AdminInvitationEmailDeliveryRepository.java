package com.pm.notificationservice.domain.repository;

import com.pm.notificationservice.domain.model.AdminInvitationEmailDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AdminInvitationEmailDeliveryRepository
        extends JpaRepository<AdminInvitationEmailDelivery, UUID> {

    @Query(
            value = """
                    SELECT event_id
                    FROM admin_invitation_email_deliveries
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
                    UPDATE admin_invitation_email_deliveries
                    SET status = 'PENDING',
                        claimed_at = NULL
                    WHERE status = 'PROCESSING'
                      AND claimed_at < :cutoff
                    """,
            nativeQuery = true
    )
    int recoverStaleClaims(@Param("cutoff") Instant cutoff);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(
            value = """
                    UPDATE admin_invitation_email_deliveries
                    SET status = 'CANCELLED',
                        claimed_at = NULL,
                        encrypted_token = NULL,
                        last_error = 'Invitation was revoked before email submission.'
                    WHERE invitation_id = :invitationId
                      AND status IN ('PENDING', 'PROCESSING')
                    """,
            nativeQuery = true
    )
    int cancelPendingDeliveries(
            @Param("invitationId") UUID invitationId
    );

    @Query("""
            SELECT delivery
            FROM AdminInvitationEmailDelivery delivery
            WHERE delivery.invitationId = :invitationId
              AND delivery.status = com.pm.notificationservice.domain.model.AdminInvitationDeliveryStatus.PROCESSING
            """)
    List<AdminInvitationEmailDelivery> findProcessingByInvitationId(
            @Param("invitationId") UUID invitationId
    );
}