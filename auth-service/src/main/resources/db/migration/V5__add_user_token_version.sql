ALTER TABLE users
    ADD COLUMN token_version BIGINT NOT NULL DEFAULT 0;

COMMENT ON COLUMN users.token_version IS
    'Version used to invalidate previously issued access tokens.';
