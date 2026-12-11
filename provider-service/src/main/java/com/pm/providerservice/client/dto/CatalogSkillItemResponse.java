package com.pm.providerservice.client.dto;

import java.util.UUID;

public record CatalogSkillItemResponse(
        UUID id,
        UUID categoryId,
        String name,
        String description,
        boolean active
) {
}