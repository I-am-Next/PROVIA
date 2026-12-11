CREATE TABLE provider_verifications
(
    id UUID PRIMARY KEY,

    provider_profile_id UUID NOT NULL,

    identity_document_media_id VARCHAR(255) NOT NULL,
    proof_of_address_media_id VARCHAR(255) NOT NULL,

    status VARCHAR(40) NOT NULL,

    submitted_at TIMESTAMP WITH TIME ZONE NOT NULL,
    reviewed_at TIMESTAMP WITH TIME ZONE,

    reviewed_by VARCHAR(255),
    review_note VARCHAR(2000),

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT fk_provider_verifications_profile
        FOREIGN KEY (provider_profile_id)
            REFERENCES provider_profiles (id)
            ON DELETE CASCADE,

    CONSTRAINT chk_provider_verifications_status
        CHECK (
            status IN (
                       'PENDING_REVIEW',
                       'VERIFIED',
                       'REJECTED',
                       'RESUBMISSION_REQUIRED'
                )
            )
);

CREATE INDEX idx_provider_verifications_provider
    ON provider_verifications (
                               provider_profile_id,
                               submitted_at DESC
        );

CREATE INDEX idx_provider_verifications_status
    ON provider_verifications (status);

CREATE INDEX idx_provider_verifications_pending
    ON provider_verifications (submitted_at ASC)
    WHERE status = 'PENDING_REVIEW';