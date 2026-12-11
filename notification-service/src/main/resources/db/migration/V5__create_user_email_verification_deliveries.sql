CREATE TABLE user_email_verification_deliveries
(
    event_id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    recipient_email VARCHAR(320) NOT NULL,
    recipient_name VARCHAR(200) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    encrypted_token TEXT,
    status VARCHAR(30) NOT NULL,
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ NOT NULL,
    claimed_at TIMESTAMPTZ,
    submitted_at TIMESTAMPTZ,
    last_error VARCHAR(4000),
    created_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT chk_user_verification_delivery_status
        CHECK (status IN (
                          'PENDING',
                          'PROCESSING',
                          'ACCEPTED_BY_PROVIDER',
                          'FAILED',
                          'EXPIRED'
            )),

    CONSTRAINT chk_user_verification_delivery_attempts
        CHECK (attempt_count >= 0)
);

CREATE INDEX idx_user_verification_delivery_status
    ON user_email_verification_deliveries (status, next_attempt_at);

CREATE INDEX idx_user_verification_delivery_claimed
    ON user_email_verification_deliveries (status, claimed_at);