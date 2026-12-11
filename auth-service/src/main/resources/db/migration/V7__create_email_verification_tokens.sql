CREATE TABLE email_verification_tokens (
                                           id UUID PRIMARY KEY,
                                           user_id UUID NOT NULL,
                                           token_hash VARCHAR(64) NOT NULL,
                                           expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
                                           consumed_at TIMESTAMP WITH TIME ZONE,
                                           revoked_at TIMESTAMP WITH TIME ZONE,
                                           created_at TIMESTAMP WITH TIME ZONE NOT NULL,

                                           CONSTRAINT fk_email_verification_user
                                               FOREIGN KEY (user_id)
                                                   REFERENCES users(id)
                                                   ON DELETE CASCADE,

                                           CONSTRAINT uk_email_verification_token_hash
                                               UNIQUE (token_hash)
);

CREATE INDEX idx_email_verification_user
    ON email_verification_tokens(user_id);

CREATE INDEX idx_email_verification_expiry
    ON email_verification_tokens(expires_at);

CREATE INDEX idx_email_verification_active_user
    ON email_verification_tokens(user_id)
    WHERE consumed_at IS NULL
      AND revoked_at IS NULL;