package com.pm.paymentservicenew.domain.repository;

import com.pm.paymentservicenew.domain.model.escrow.Escrow;
import com.pm.paymentservicenew.domain.model.escrow.EscrowStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface EscrowRepository extends JpaRepository<Escrow, UUID> {

    Optional<Escrow> findByPaymentId(UUID paymentId);

    Optional<Escrow> findByBookingId(UUID bookingId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT e
            FROM Escrow e
            WHERE e.bookingId = :bookingId
            """)
    Optional<Escrow> findByBookingIdForUpdate(
            @Param("bookingId") UUID bookingId
    );

    @Query("""
            SELECT COALESCE(SUM(e.totalAmount - e.releasedAmount), 0)
            FROM Escrow e
            WHERE e.providerId = :providerId
              AND e.status IN :statuses
            """)
    BigDecimal sumRemainingAmountByProviderIdAndStatuses(
            @Param("providerId") UUID providerId,
            @Param("statuses") Collection<EscrowStatus> statuses
    );

    long countByProviderIdAndStatusIn(
            UUID providerId,
            Collection<EscrowStatus> statuses
    );
}