package com.pm.paymentservicenew.api.controller;

import com.pm.paymentservicenew.api.response.ApiResponse;
import com.pm.paymentservicenew.application.dto.response.ProviderFinancialSummaryResponse;
import com.pm.paymentservicenew.application.dto.response.WalletResponse;
import com.pm.paymentservicenew.application.dto.response.WalletTransactionResponse;
import com.pm.paymentservicenew.application.service.ProviderFinancialSummaryService;
import com.pm.paymentservicenew.application.service.WalletService;
import com.pm.paymentservicenew.security.SecurityUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/wallet")
@PreAuthorize("hasRole('PROVIDER')")
public class WalletController {

    private final WalletService walletService;
    private final ProviderFinancialSummaryService financialSummaryService;

    public WalletController(
            WalletService walletService,
            ProviderFinancialSummaryService financialSummaryService
    ) {
        this.walletService = walletService;
        this.financialSummaryService = financialSummaryService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<WalletResponse>> getWallet() {

        UUID providerId = SecurityUtils.getCurrentUserId();

        WalletResponse response = walletService.getWallet(providerId);

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/transactions")
    public ResponseEntity<ApiResponse<List<WalletTransactionResponse>>>
    getTransactions() {

        UUID providerId = SecurityUtils.getCurrentUserId();

        List<WalletTransactionResponse> response =
                walletService.getTransactions(providerId);

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/financial-summary")
    public ResponseEntity<ApiResponse<ProviderFinancialSummaryResponse>>
    getFinancialSummary() {

        UUID providerId = SecurityUtils.getCurrentUserId();

        ProviderFinancialSummaryResponse response =
                financialSummaryService.getFinancialSummary(providerId);

        return ResponseEntity.ok(ApiResponse.success(response));
    }
}