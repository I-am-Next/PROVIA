ALTER TABLE provider_profiles
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

CREATE TABLE provider_account_status_history
(
    id                  UUID PRIMARY KEY,
    provider_profile_id UUID         NOT NULL,
    account_active      BOOLEAN      NOT NULL,
    reason              VARCHAR(1000) NOT NULL,
    changed_by          VARCHAR(64)   NOT NULL,
    changed_at          TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT fk_provider_account_history_profile
        FOREIGN KEY (provider_profile_id)
            REFERENCES provider_profiles (id)
);

CREATE INDEX idx_provider_account_history_provider
    ON provider_account_status_history (
                                        provider_profile_id,
                                        changed_at DESC
        );