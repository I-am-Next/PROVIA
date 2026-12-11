CREATE TABLE provider_skill_assessments
(
    id UUID PRIMARY KEY,

    provider_profile_id UUID NOT NULL,

    previous_assessment_id UUID,

    status VARCHAR(40) NOT NULL,

    assessor_user_id VARCHAR(150),

    scheduled_at TIMESTAMP WITH TIME ZONE,

    started_at TIMESTAMP WITH TIME ZONE,

    completed_at TIMESTAMP WITH TIME ZONE,

    assessment_notes VARCHAR(4000),

    reassessment_due_date DATE,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL,

    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT fk_skill_assessment_provider
        FOREIGN KEY (provider_profile_id)
            REFERENCES provider_profiles (id)
            ON DELETE CASCADE,

    CONSTRAINT fk_skill_assessment_previous
        FOREIGN KEY (previous_assessment_id)
            REFERENCES provider_skill_assessments (id)
            ON DELETE SET NULL,

    CONSTRAINT chk_skill_assessment_status
        CHECK (
            status IN (
                       'PENDING_SCHEDULING',
                       'SCHEDULED',
                       'IN_PROGRESS',
                       'VERIFIED',
                       'REJECTED',
                       'REASSESSMENT_REQUIRED'
                )
            ),

    CONSTRAINT chk_skill_assessment_dates
        CHECK (
            completed_at IS NULL
                OR started_at IS NOT NULL
            ),

    CONSTRAINT chk_skill_assessment_schedule
        CHECK (
            status NOT IN ('SCHEDULED', 'IN_PROGRESS')
                OR (
                assessor_user_id IS NOT NULL
                    AND scheduled_at IS NOT NULL
                )
            )
);

CREATE INDEX idx_skill_assessments_provider_profile_id
    ON provider_skill_assessments (provider_profile_id);

CREATE INDEX idx_skill_assessments_status
    ON provider_skill_assessments (status);

CREATE INDEX idx_skill_assessments_assessor_user_id
    ON provider_skill_assessments (assessor_user_id);

CREATE INDEX idx_skill_assessments_scheduled_at
    ON provider_skill_assessments (scheduled_at);


CREATE TABLE provider_assessment_skills
(
    assessment_id UUID NOT NULL,

    skill_order INTEGER NOT NULL,

    skill_name VARCHAR(150) NOT NULL,

    CONSTRAINT pk_provider_assessment_skills
        PRIMARY KEY (assessment_id, skill_order),

    CONSTRAINT fk_assessment_skills_assessment
        FOREIGN KEY (assessment_id)
            REFERENCES provider_skill_assessments (id)
            ON DELETE CASCADE,

    CONSTRAINT chk_assessment_skill_order
        CHECK (skill_order >= 0)
);


CREATE TABLE provider_assessment_evidence
(
    assessment_id UUID NOT NULL,

    media_id UUID NOT NULL,

    CONSTRAINT pk_provider_assessment_evidence
        PRIMARY KEY (assessment_id, media_id),

    CONSTRAINT fk_assessment_evidence_assessment
        FOREIGN KEY (assessment_id)
            REFERENCES provider_skill_assessments (id)
            ON DELETE CASCADE
);


CREATE INDEX idx_assessment_evidence_media_id
    ON provider_assessment_evidence (media_id);