package com.pm.providerservice.client.dto;

public record MediaValidationData(
        String mediaId,
        String mediaType,
        String visibility,
        boolean valid
) {
}