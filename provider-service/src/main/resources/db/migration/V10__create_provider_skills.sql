CREATE TABLE provider_skills
(
    id UUID PRIMARY KEY,

    provider_profile_id UUID NOT NULL,
    category_id UUID NOT NULL,
    skill_id UUID,

    proposed_skill_name VARCHAR(150),
    description VARCHAR(1000),

    status VARCHAR(40) NOT NULL,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT fk_provider_skills_profile
        FOREIGN KEY (provider_profile_id)
            REFERENCES provider_profiles (id)
            ON DELETE CASCADE,

    CONSTRAINT uk_provider_skills_provider_skill
        UNIQUE (provider_profile_id, skill_id),

    CONSTRAINT chk_provider_skills_identity
        CHECK (
            (
                skill_id IS NOT NULL
                    AND proposed_skill_name IS NULL
                )
                OR
            (
                skill_id IS NULL
                    AND proposed_skill_name IS NOT NULL
                    AND length(trim(proposed_skill_name)) > 0
                )
            )
);

CREATE INDEX idx_provider_skills_provider_profile
    ON provider_skills (provider_profile_id);

CREATE INDEX idx_provider_skills_category
    ON provider_skills (category_id);

CREATE INDEX idx_provider_skills_skill
    ON provider_skills (skill_id);

CREATE INDEX idx_provider_skills_status
    ON provider_skills (status);

CREATE INDEX idx_provider_skills_proposed_name
    ON provider_skills (lower(proposed_skill_name))
    WHERE proposed_skill_name IS NOT NULL;