package com.pm.paymentservicenew.application.service;

import com.pm.paymentservicenew.application.dto.response.ProviderFinancialSummaryResponse;

import java.util.UUID;

public interface ProviderFinancialSummaryService {

    ProviderFinancialSummaryResponse getFinancialSummary(UUID providerId);
}