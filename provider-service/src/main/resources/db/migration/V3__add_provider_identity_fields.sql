-- Add provider identity classification.
-- Existing profiles are treated as BUSINESS providers.

ALTER TABLE provider_profiles
    ADD COLUMN provider_type VARCHAR(20) NOT NULL DEFAULT 'BUSINESS';

ALTER TABLE provider_profiles
    ADD COLUMN first_name VARCHAR(100);

ALTER TABLE provider_profiles
    ADD COLUMN last_name VARCHAR(100);

ALTER TABLE provider_profiles
    ADD COLUMN display_name VARCHAR(255);

ALTER TABLE provider_profiles
    ADD COLUMN business_logo_media_id UUID;

-- Preserve the existing business name as the display name
-- for all profiles that already exist.
UPDATE provider_profiles
SET display_name = business_name;

ALTER TABLE provider_profiles
    ALTER COLUMN display_name SET NOT NULL;

-- Individual providers do not need a business name.
ALTER TABLE provider_profiles
    ALTER COLUMN business_name DROP NOT NULL;

ALTER TABLE provider_profiles
    ADD CONSTRAINT chk_provider_profiles_provider_type
        CHECK (provider_type IN ('INDIVIDUAL', 'BUSINESS'));

ALTER TABLE provider_profiles
    ADD CONSTRAINT chk_provider_profiles_identity
        CHECK (
            (
                provider_type = 'BUSINESS'
                    AND business_name IS NOT NULL
                )
                OR
            (
                provider_type = 'INDIVIDUAL'
                    AND first_name IS NOT NULL
                    AND last_name IS NOT NULL
                )
            );

CREATE INDEX idx_provider_profiles_provider_type
    ON provider_profiles (provider_type);