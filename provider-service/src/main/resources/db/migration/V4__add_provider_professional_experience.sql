-- Provider Service V4
-- Adds professional biography and declared years of experience.

ALTER TABLE provider_profiles
ALTER COLUMN description TYPE VARCHAR(2000);

ALTER TABLE provider_profiles
    ADD COLUMN years_of_experience INTEGER;

ALTER TABLE provider_profiles
    ADD CONSTRAINT chk_provider_profiles_years_experience
        CHECK (
            years_of_experience IS NULL
                OR years_of_experience BETWEEN 0 AND 60
            );

COMMENT ON COLUMN provider_profiles.description
    IS 'Provider professional biography or introduction';

COMMENT ON COLUMN provider_profiles.years_of_experience
    IS 'Provider-declared years of professional experience';


