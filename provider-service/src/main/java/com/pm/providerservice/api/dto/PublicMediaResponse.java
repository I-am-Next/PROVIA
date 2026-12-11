package com.pm.providerservice.api.dto;

import java.time.Instant;

public record PublicMediaResponse(
        String mediaId,
        String contentType,
        long size,
        String url,
        Instant uploadedAt
) {
}
