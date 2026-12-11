ALTER TABLE provider_profiles
    ADD COLUMN account_active BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE provider_verifications
DROP CONSTRAINT IF EXISTS chk_provider_verifications_status;

ALTER TABLE provider_verifications
    ADD CONSTRAINT chk_provider_verifications_status
        CHECK (
            status IN (
                       'PENDING_REVIEW',
                       'VERIFIED',
                       'REJECTED',
                       'RESUBMISSION_REQUIRED',
                       'SUSPENDED'
                )
            );
