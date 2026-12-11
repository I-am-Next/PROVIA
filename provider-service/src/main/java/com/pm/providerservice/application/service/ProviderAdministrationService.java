package com.pm.providerservice.application.service;

import com.pm.providerservice.api.dto.request.ProviderAccountActionRequest;
import com.pm.providerservice.api.dto.response.AdminProviderPageResponse;
import com.pm.providerservice.api.dto.response.AdminProviderResponse;
import com.pm.providerservice.api.dto.response.ProviderAccountStatusHistoryResponse;
import com.pm.providerservice.domain.ProviderType;

import java.util.List;
import java.util.UUID;

public interface ProviderAdministrationService {

    AdminProviderPageResponse getProviders(
            String search,
            Boolean accountActive,
            Boolean identityVerified,
            ProviderType providerType,
            String category,
            int page,
            int size,
            String sortBy,
            String direction
    );

    AdminProviderResponse getProvider(UUID providerProfileId);

    AdminProviderResponse suspendAccount(
            UUID providerProfileId,
            UUID adminAccountId,
            ProviderAccountActionRequest request
    );

    AdminProviderResponse reactivateAccount(
            UUID providerProfileId,
            UUID adminAccountId,
            ProviderAccountActionRequest request
    );

    List<ProviderAccountStatusHistoryResponse> getAccountStatusHistory(
            UUID providerProfileId
    );
}