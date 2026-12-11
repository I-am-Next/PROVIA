package com.pm.providerservice.api.dto;

import java.util.List;

public record MediaGalleryResponse(
        List<PublicMediaResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
