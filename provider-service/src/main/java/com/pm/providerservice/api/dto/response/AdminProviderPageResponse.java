package com.pm.providerservice.api.dto.response;

import org.springframework.data.domain.Page;

import java.util.List;

public record AdminProviderPageResponse(
        List<AdminProviderResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {

    public static AdminProviderPageResponse from(
            Page<?> source,
            List<AdminProviderResponse> content
    ) {
        return new AdminProviderPageResponse(
                content,
                source.getNumber(),
                source.getSize(),
                source.getTotalElements(),
                source.getTotalPages(),
                source.isFirst(),
                source.isLast()
        );
    }
}
