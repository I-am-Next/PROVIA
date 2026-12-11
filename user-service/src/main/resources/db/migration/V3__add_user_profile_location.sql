ALTER TABLE user_profiles
    ADD COLUMN country VARCHAR(100),
    ADD COLUMN state VARCHAR(100),
    ADD COLUMN city VARCHAR(100),
    ADD COLUMN area VARCHAR(150),
    ADD COLUMN latitude DOUBLE PRECISION,
    ADD COLUMN longitude DOUBLE PRECISION,
    ADD COLUMN location_updated_at TIMESTAMP(6) WITH TIME ZONE;

ALTER TABLE user_profiles
    ADD CONSTRAINT chk_user_profiles_latitude
        CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),

    ADD CONSTRAINT chk_user_profiles_longitude
        CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180);