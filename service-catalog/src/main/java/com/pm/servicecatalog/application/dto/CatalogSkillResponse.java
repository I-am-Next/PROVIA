package com.pm.servicecatalog.application.dto;

import java.util.UUID;

public record CatalogSkillResponse(
        UUID id,
        UUID categoryId,
        String name,
        String description,
        boolean active
) {
}