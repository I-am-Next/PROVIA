ALTER TABLE provider_profiles
    ADD COLUMN accepting_bookings BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE provider_profiles
    ADD COLUMN availability_updated_at TIMESTAMP WITH TIME ZONE;
