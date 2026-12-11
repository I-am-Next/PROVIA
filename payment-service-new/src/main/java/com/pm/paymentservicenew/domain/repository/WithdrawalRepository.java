package com.pm.paymentservicenew.domain.repository;

import com.pm.paymentservicenew.domain.model.withdrawal.Withdrawal;
import com.pm.paymentservicenew.domain.model.withdrawal.WithdrawalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WithdrawalRepository
        extends JpaRepository<Withdrawal, UUID> {

    Optional<Withdrawal> findByIdAndProviderId(
            UUID withdrawalId,
            UUID providerId
    );

    List<Withdrawal> findByProviderId(
            UUID providerId
    );

    @Query("""
            SELECT COALESCE(SUM(w.amount), 0)
            FROM Withdrawal w
            WHERE w.providerId = :providerId
              AND w.status = :status
            """)
    BigDecimal sumAmountByProviderIdAndStatus(
            @Param("providerId") UUID providerId,
            @Param("status") WithdrawalStatus status
    );
}