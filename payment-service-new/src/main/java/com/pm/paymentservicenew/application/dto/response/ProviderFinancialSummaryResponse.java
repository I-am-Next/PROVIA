package com.pm.paymentservicenew.application.dto.response;

import java.math.BigDecimal;

public record ProviderFinancialSummaryResponse(

        WalletSummary wallet,

        EarningsSummary earnings,

        WithdrawalSummary withdrawals,

        EscrowSummary escrow

) {

    public record WalletSummary(
            BigDecimal availableBalance,
            BigDecimal pendingBalance,
            BigDecimal reservedBalance,
            BigDecimal totalBalance
    ) {
    }

    public record EarningsSummary(
            BigDecimal materialsAdvances,
            BigDecimal labourPayments,
            BigDecimal totalReleasedToWallet
    ) {
    }

    public record WithdrawalSummary(
            BigDecimal totalCompleted,
            BigDecimal totalPending,
            BigDecimal totalProcessing
    ) {
    }

    public record EscrowSummary(
            BigDecimal currentlyHeld,
            long numberOfActiveEscrows
    ) {
    }
}