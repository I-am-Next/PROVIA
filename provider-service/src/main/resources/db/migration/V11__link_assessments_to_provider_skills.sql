CREATE TABLE provider_assessment_provider_skills
(
    assessment_id UUID NOT NULL,
    provider_skill_id UUID NOT NULL,

    CONSTRAINT pk_provider_assessment_provider_skills
        PRIMARY KEY (assessment_id, provider_skill_id),

    CONSTRAINT fk_assessment_provider_skills_assessment
        FOREIGN KEY (assessment_id)
            REFERENCES provider_skill_assessments (id)
            ON DELETE CASCADE,

    CONSTRAINT fk_assessment_provider_skills_skill
        FOREIGN KEY (provider_skill_id)
            REFERENCES provider_skills (id)
            ON DELETE RESTRICT
);

CREATE INDEX idx_assessment_provider_skills_skill
    ON provider_assessment_provider_skills (provider_skill_id);