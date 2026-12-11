CREATE TABLE provider_skill_proposals
(
    proposal_id UUID NOT NULL,
    source_event_id UUID NOT NULL,
    provider_id UUID NOT NULL,
    category_id UUID NOT NULL,

    proposed_skill_name VARCHAR(150) NOT NULL,
    description VARCHAR(1000),

    status VARCHAR(30) NOT NULL,

    canonical_skill_id UUID,
    reviewer_user_id VARCHAR(255),
    review_note VARCHAR(1000),

    created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,

    CONSTRAINT pk_provider_skill_proposals
        PRIMARY KEY (proposal_id),

    CONSTRAINT uk_provider_skill_proposals_source_event
        UNIQUE (source_event_id),

    CONSTRAINT fk_provider_skill_proposals_category
        FOREIGN KEY (category_id)
            REFERENCES service_categories (id),

    CONSTRAINT chk_provider_skill_proposals_status
        CHECK (
            status IN (
                       'PENDING_REVIEW',
                       'APPROVED',
                       'REJECTED',
                       'DUPLICATE'
                )
            )
);

CREATE INDEX idx_skill_proposals_status_created
    ON provider_skill_proposals (status, created_at);

CREATE INDEX idx_skill_proposals_provider
    ON provider_skill_proposals (provider_id);

CREATE INDEX idx_skill_proposals_category
    ON provider_skill_proposals (category_id);