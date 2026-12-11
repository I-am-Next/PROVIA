
CREATE TABLE password_reset_tokens (
                                       id UUID PRIMARY KEY,
                                       user_id UUID NOT NULL,
                                       token_hash VARCHAR(64) NOT NULL,
                                       expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
                                       consumed_at TIMESTAMP WITH TIME ZONE,
                                       revoked_at TIMESTAMP WITH TIME ZONE,
                                       created_at TIMESTAMP WITH TIME ZONE NOT NULL,
                                       attempt_count INTEGER NOT NULL DEFAULT 0,

                                       CONSTRAINT fk_password_reset_user
                                           FOREIGN KEY (user_id)
                                               REFERENCES users(id)
                                               ON DELETE CASCADE,

                                       CONSTRAINT uk_password_reset_token_hash
                                           UNIQUE (token_hash),

                                       CONSTRAINT chk_password_reset_attempt_count
                                           CHECK (attempt_count >= 0)
);

CREATE INDEX idx_password_reset_user
    ON password_reset_tokens(user_id);

CREATE INDEX idx_password_reset_expiry
    ON password_reset_tokens(expires_at);

CREATE INDEX idx_password_reset_active_user
    ON password_reset_tokens(user_id)
    WHERE consumed_at IS NULL
      AND revoked_at IS NULL;
