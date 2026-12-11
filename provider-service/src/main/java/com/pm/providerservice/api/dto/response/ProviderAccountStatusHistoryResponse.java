package com.pm.providerservice.api.dto.response;

import com.pm.providerservice.domain.ProviderAccountStatusHistory;

import java.time.Instant;
import java.util.UUID;

public record ProviderAccountStatusHistoryResponse(
        UUID id,
        UUID providerProfileId,
        boolean accountActive,
        String reason,
        String changedBy,
        Instant changedAt
) {

    public static ProviderAccountStatusHistoryResponse from(
            ProviderAccountStatusHistory history
    ) {
        return new ProviderAccountStatusHistoryResponse(
                history.getId(),
                history.getProviderProfile().getId(),
                history.isAccountActive(),
                history.getReason(),
                history.getChangedBy(),
                history.getChangedAt()
        );
    }
}