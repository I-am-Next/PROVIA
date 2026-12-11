ALTER TABLE users
    ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT TRUE;

COMMENT ON COLUMN users.email_verified IS
    'Whether the account email address has been verified. Existing accounts are preserved as verified during rollout.';

-- Google/OIDC identities may not have a local password.
ALTER TABLE users
    ALTER COLUMN password DROP NOT NULL;