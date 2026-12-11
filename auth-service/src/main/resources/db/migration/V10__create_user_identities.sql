CREATE TABLE user_identities (
                                 id UUID NOT NULL,
                                 user_id UUID NOT NULL,
                                 provider VARCHAR(30) NOT NULL,
                                 provider_subject VARCHAR(255) NOT NULL,
                                 created_at TIMESTAMP(6) WITHOUT TIME ZONE NOT NULL,

                                 CONSTRAINT pk_user_identities
                                     PRIMARY KEY (id),

                                 CONSTRAINT fk_user_identity_user
                                     FOREIGN KEY (user_id)
                                         REFERENCES users (id)
                                         ON DELETE CASCADE,

                                 CONSTRAINT uk_user_identity_provider_subject
                                     UNIQUE (provider, provider_subject),

                                 CONSTRAINT uk_user_identity_user_provider
                                     UNIQUE (user_id, provider),

                                 CONSTRAINT chk_user_identity_provider
                                     CHECK (provider IN ('GOOGLE'))
);

CREATE INDEX idx_user_identity_user_id
    ON user_identities (user_id);