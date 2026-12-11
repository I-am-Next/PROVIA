package com.pm.paymentservicenew.application.service;

import com.pm.paymentservicenew.application.dto.response.ProviderFinancialSummaryResponse;
import com.pm.paymentservicenew.application.dto.response.WalletResponse;
import com.pm.paymentservicenew.domain.model.escrow.EscrowReleaseType;
import com.pm.paymentservicenew.domain.model.escrow.EscrowStatus;
import com.pm.paymentservicenew.domain.model.withdrawal.WithdrawalStatus;
import com.pm.paymentservicenew.domain.repository.EscrowReleaseRepository;
import com.pm.paymentservicenew.domain.repository.EscrowRepository;
import com.pm.paymentservicenew.domain.repository.WithdrawalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ProviderFinancialSummaryServiceImpl
        implements ProviderFinancialSummaryService {

    private final WalletService walletService;
    private final EscrowRepository escrowRepository;
    private final EscrowReleaseRepository escrowReleaseRepository;
    private final WithdrawalRepository withdrawalRepository;

    public ProviderFinancialSummaryServiceImpl(
            WalletService walletService,
            EscrowRepository escrowRepository,
            EscrowReleaseRepository escrowReleaseRepository,
            WithdrawalRepository withdrawalRepository
    ) {
        this.walletService = walletService;
        this.escrowRepository = escrowRepository;
        this.escrowReleaseRepository = escrowReleaseRepository;
        this.withdrawalRepository = withdrawalRepository;
    }

    @Override
    @Transactional
    public ProviderFinancialSummaryResponse getFinancialSummary(UUID providerId) {

        Objects.requireNonNull(
                providerId,
                "Provider ID must not be null."
        );

        WalletResponse wallet = walletService.getWallet(providerId);

        BigDecimal materialsAdvances =
                escrowReleaseRepository.sumAmountByProviderIdAndReleaseType(
                        providerId,
                        EscrowReleaseType.MATERIALS
                );

        BigDecimal labourPayments =
                escrowReleaseRepository.sumAmountByProviderIdAndReleaseType(
                        providerId,
                        EscrowReleaseType.LABOUR
                );

        BigDecimal totalReleasedToWallet =
                materialsAdvances.add(labourPayments);

        BigDecimal totalCompletedWithdrawals =
                withdrawalRepository.sumAmountByProviderIdAndStatus(
                        providerId,
                        WithdrawalStatus.COMPLETED
                );

        BigDecimal totalPendingWithdrawals =
                withdrawalRepository.sumAmountByProviderIdAndStatus(
                        providerId,
                        WithdrawalStatus.PENDING
                );

        BigDecimal totalProcessingWithdrawals =
                withdrawalRepository.sumAmountByProviderIdAndStatus(
                        providerId,
                        WithdrawalStatus.PROCESSING
                );

        List<EscrowStatus> activeStatuses = List.of(
                EscrowStatus.HOLDING,
                EscrowStatus.PARTIALLY_RELEASED
        );

        BigDecimal currentlyHeld =
                escrowRepository.sumRemainingAmountByProviderIdAndStatuses(
                        providerId,
                        activeStatuses
                );

        long activeEscrowCount =
                escrowRepository.countByProviderIdAndStatusIn(
                        providerId,
                        activeStatuses
                );

        return new ProviderFinancialSummaryResponse(

                new ProviderFinancialSummaryResponse.WalletSummary(
                        wallet.availableBalance(),
                        wallet.pendingBalance(),
                        wallet.reservedBalance(),
                        wallet.totalBalance()
                ),

                new ProviderFinancialSummaryResponse.EarningsSummary(
                        materialsAdvances,
                        labourPayments,
                        totalReleasedToWallet
                ),

                new ProviderFinancialSummaryResponse.WithdrawalSummary(
                        totalCompletedWithdrawals,
                        totalPendingWithdrawals,
                        totalProcessingWithdrawals
                ),

                new ProviderFinancialSummaryResponse.EscrowSummary(
                        currentlyHeld,
                        activeEscrowCount
                )

        );
    }
}