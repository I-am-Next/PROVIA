package com.pm.paymentservicenew.domain.repository;

import com.pm.paymentservicenew.domain.model.escrow.EscrowRelease;
import com.pm.paymentservicenew.domain.model.escrow.EscrowReleaseType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface EscrowReleaseRepository
        extends JpaRepository<EscrowRelease, UUID> {

    List<EscrowRelease> findByEscrowIdOrderByReleasedAtAsc(
            UUID escrowId
    );

    List<EscrowRelease> findByBookingIdOrderByReleasedAtAsc(
            UUID bookingId
    );

    List<EscrowRelease> findByProviderIdOrderByReleasedAtDesc(
            UUID providerId
    );

    List<EscrowRelease> findByBookingIdAndReleaseType(
            UUID bookingId,
            EscrowReleaseType releaseType
    );

    @Query("""
            SELECT COALESCE(SUM(r.amount), 0)
            FROM EscrowRelease r
            WHERE r.providerId = :providerId
              AND r.releaseType = :releaseType
            """)
    BigDecimal sumAmountByProviderIdAndReleaseType(
            @Param("providerId") UUID providerId,
            @Param("releaseType") EscrowReleaseType releaseType
    );
}