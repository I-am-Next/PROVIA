CREATE TABLE provider_role_grant_inbox
(
    event_id UUID PRIMARY KEY,

    provider_id UUID NOT NULL,

    auth_user_id UUID NOT NULL,

    processed_at TIMESTAMP WITH TIME ZONE NOT NULL
        DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_provider_role_grant_inbox_auth_user
    ON provider_role_grant_inbox (auth_user_id);

CREATE INDEX idx_provider_role_grant_inbox_provider
    ON provider_role_grant_inbox (provider_id);