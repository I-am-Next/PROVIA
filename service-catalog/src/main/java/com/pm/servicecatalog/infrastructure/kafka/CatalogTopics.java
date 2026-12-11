package com.pm.servicecatalog.infrastructure.kafka;

public final class CatalogTopics {

    public static final String CATEGORY_EVENTS =
            "catalog-category-events";

    public static final String SERVICE_ITEM_EVENTS =
            "catalog-service-item-events";

    public static final String SKILL_EVENTS =
            "catalog-skill-events";

    public static final String SKILL_SERVICE_MAPPING_EVENTS =
            "catalog-skill-service-mapping-events";

    public static final String PROVIDER_SKILL_PROPOSED =
            "provider-skill-proposal-events";

    public static final String PROVIDER_SKILL_PROPOSAL_REVIEWED =
            "provider-skill-proposal-reviewed";

    private CatalogTopics() {
    }
}