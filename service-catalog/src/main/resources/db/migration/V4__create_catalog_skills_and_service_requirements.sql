-- ============================================================
-- CANONICAL CATALOG SKILLS
-- ============================================================

CREATE TABLE catalog_skills
(
    id UUID NOT NULL,
    category_id UUID NOT NULL,

    name VARCHAR(150) NOT NULL,
    normalized_name VARCHAR(150) NOT NULL,
    description VARCHAR(1000),

    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,

    CONSTRAINT pk_catalog_skills
        PRIMARY KEY (id),

    CONSTRAINT fk_catalog_skills_category
        FOREIGN KEY (category_id)
            REFERENCES service_categories (id),

    CONSTRAINT uk_catalog_skills_category_name
        UNIQUE (category_id, normalized_name)
);

CREATE INDEX idx_catalog_skills_category
    ON catalog_skills (category_id);

CREATE INDEX idx_catalog_skills_active
    ON catalog_skills (active);


-- ============================================================
-- SERVICE TO SKILL REQUIREMENTS
-- ============================================================

CREATE TABLE service_skill_requirements
(
    id UUID NOT NULL,
    service_item_id UUID NOT NULL,
    skill_id UUID NOT NULL,

    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,

    CONSTRAINT pk_service_skill_requirements
        PRIMARY KEY (id),

    CONSTRAINT fk_service_skill_requirements_service
        FOREIGN KEY (service_item_id)
            REFERENCES service_items (id)
            ON DELETE CASCADE,

    CONSTRAINT fk_service_skill_requirements_skill
        FOREIGN KEY (skill_id)
            REFERENCES catalog_skills (id),

    CONSTRAINT uk_service_skill_requirement
        UNIQUE (service_item_id, skill_id)
);

CREATE INDEX idx_service_skill_requirements_service
    ON service_skill_requirements (service_item_id);

CREATE INDEX idx_service_skill_requirements_skill
    ON service_skill_requirements (skill_id);

CREATE INDEX idx_service_skill_requirements_active
    ON service_skill_requirements (active);


-- ============================================================
-- SERVICE QUALIFICATION RULE
-- Default existing services to ANY.
-- Admin must configure at least one required skill before
-- a service can be treated as qualification-ready.
-- ============================================================

CREATE TABLE service_skill_qualification_rules
(
    service_item_id UUID NOT NULL,
    qualification_rule VARCHAR(10) NOT NULL DEFAULT 'ANY',

    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,

    CONSTRAINT pk_service_skill_qualification_rules
        PRIMARY KEY (service_item_id),

    CONSTRAINT fk_service_skill_qualification_rules_service
        FOREIGN KEY (service_item_id)
            REFERENCES service_items (id)
            ON DELETE CASCADE,

    CONSTRAINT chk_service_skill_qualification_rule
        CHECK (qualification_rule IN ('ANY', 'ALL'))
);

-- Existing catalogue services receive the backward-compatible default.
INSERT INTO service_skill_qualification_rules
(
    service_item_id,
    qualification_rule,
    created_at,
    updated_at
)
SELECT
    id,
    'ANY',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM service_items;


-- ============================================================
-- LINK REVIEWED PROPOSALS TO CANONICAL SKILLS
-- ============================================================

ALTER TABLE provider_skill_proposals
    ADD CONSTRAINT fk_provider_skill_proposals_canonical_skill
        FOREIGN KEY (canonical_skill_id)
            REFERENCES catalog_skills (id);

CREATE INDEX idx_provider_skill_proposals_canonical_skill
    ON provider_skill_proposals (canonical_skill_id);