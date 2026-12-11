package com.pm.providerservice.client.dto;

public record MediaValidationApiResponse(
        boolean success,
        MediaValidationData data,
        Object error
) {
}