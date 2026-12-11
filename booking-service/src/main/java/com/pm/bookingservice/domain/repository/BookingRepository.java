package com.pm.bookingservice.domain.repository;

import com.pm.bookingservice.domain.model.Booking;
import com.pm.bookingservice.domain.model.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, UUID> {

    Page<Booking> findByUserId(
            UUID userId,
            Pageable pageable
    );

    Page<Booking> findByUserIdAndStatusIn(
            UUID userId,
            Collection<BookingStatus> statuses,
            Pageable pageable
    );

    Page<Booking> findByProviderUserId(
            UUID providerUserId,
            Pageable pageable
    );

    Page<Booking> findByProviderUserIdAndStatus(
            UUID providerUserId,
            BookingStatus status,
            Pageable pageable
    );

    Page<Booking> findByStatus(
            BookingStatus status,
            Pageable pageable
    );

    boolean existsByIdAndUserId(
            UUID bookingId,
            UUID userId
    );

    boolean existsByIdAndProviderUserId(
            UUID bookingId,
            UUID providerUserId
    );

    long countByUserId(UUID userId);

    long countByUserIdAndStatusIn(
            UUID userId,
            Collection<BookingStatus> statuses
    );

    List<Booking> findByUserIdAndScheduledStartAfterAndStatusNotInOrderByScheduledStartAsc(
            UUID userId,
            LocalDateTime now,
            Collection<BookingStatus> statuses
    );

    List<Booking> findTop5ByUserIdOrderByCreatedAtDesc(UUID userId);

    long countByProviderUserId(UUID providerUserId);

    long countByProviderUserIdAndStatusIn(
            UUID providerUserId,
            Collection<BookingStatus> statuses
    );

    /**
     * Current provider jobs:
     * - All non-terminal bookings.
     * - Terminal bookings whose terminal timestamp is within
     *   the retention window.
     */
    @Query("""
            SELECT b
            FROM Booking b
            WHERE b.providerUserId = :providerId
              AND (
                    b.terminalAt IS NULL
                    OR b.terminalAt > :cutoff
              )
            """)
    Page<Booking> findCurrentProviderJobs(
            @Param("providerId") UUID providerId,
            @Param("cutoff") Instant cutoff,
            Pageable pageable
    );

    /**
     * Historical provider jobs:
     * Terminal bookings older than or equal to the retention cutoff.
     */
    @Query("""
            SELECT b
            FROM Booking b
            WHERE b.providerUserId = :providerId
              AND b.terminalAt IS NOT NULL
              AND b.terminalAt <= :cutoff
            """)
    Page<Booking> findProviderJobHistory(
            @Param("providerId") UUID providerId,
            @Param("cutoff") Instant cutoff,
            Pageable pageable
    );


    /**
     * Retrieves a bounded batch of unanswered booking requests
     * that have passed their expiry cutoff.
     *
     * PESSIMISTIC_WRITE prevents multiple scheduler instances
     * from processing the same booking concurrently.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Booking>
    findTop100ByStatusAndCreatedAtLessThanEqualOrderByCreatedAtAsc(
            BookingStatus status,
            Instant cutoff
    );

    @EntityGraph(attributePaths = "mediaAttachmentIds")
    @Query("SELECT b FROM Booking b WHERE b.id = :bookingId")
    Optional<Booking> findByIdWithMediaAttachments(
            @Param("bookingId") UUID bookingId
    );
}