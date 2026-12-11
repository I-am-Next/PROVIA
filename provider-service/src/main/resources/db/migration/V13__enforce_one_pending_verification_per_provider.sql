
-- A provider must not have more than one verification
-- submission awaiting administrator review.

CREATE UNIQUE INDEX uq_provider_verifications_one_pending_per_provider
    ON provider_verifications (provider_profile_id)
    WHERE status = 'PENDING_REVIEW';
