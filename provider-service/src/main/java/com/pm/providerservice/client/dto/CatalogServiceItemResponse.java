package com.pm.providerservice.client.dto;

import java.util.List;
import java.util.UUID;

public record CatalogServiceItemResponse(
        UUID id,
        String name,
        String description,
        UUID categoryId,
        String categoryName,
        boolean active,
        String qualificationRule,
        List<CatalogSkillItemResponse> requiredSkills
) {

    public CatalogServiceItemResponse {
        requiredSkills = requiredSkills == null
                ? List.of()
                : List.copyOf(requiredSkills);
    }

    public CatalogServiceItemResponse(
            UUID id,
            String name,
            String description,
            UUID categoryId,
            String categoryName,
            boolean active
    ) {
        this(
                id,
                name,
                description,
                categoryId,
                categoryName,
                active,
                "ANY",
                List.of()
        );
    }
}