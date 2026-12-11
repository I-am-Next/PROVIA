-- ============================================================
-- V8 - Provider Operating Locations
--
-- A provider profile can have one primary operating location.
-- Location data is owned by Provider Service.
-- ============================================================

CREATE TABLE provider_operating_locations (
                                              id UUID NOT NULL,

                                              provider_profile_id UUID NOT NULL,

                                              address_line1 VARCHAR(255) NOT NULL,
                                              address_line2 VARCHAR(255),

                                              city VARCHAR(100) NOT NULL,
                                              state VARCHAR(100) NOT NULL,
                                              country VARCHAR(100) NOT NULL,
                                              country_code VARCHAR(2) NOT NULL,

                                              postal_code VARCHAR(30),
                                              landmark VARCHAR(255),

                                              latitude NUMERIC(10, 7),
                                              longitude NUMERIC(10, 7),

                                              created_at TIMESTAMP WITH TIME ZONE NOT NULL,
                                              updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

                                              CONSTRAINT pk_provider_operating_locations
                                                  PRIMARY KEY (id),

                                              CONSTRAINT uk_provider_operating_locations_profile
                                                  UNIQUE (provider_profile_id),

                                              CONSTRAINT fk_operating_location_provider_profile
                                                  FOREIGN KEY (provider_profile_id)
                                                      REFERENCES provider_profiles (id)
                                                      ON DELETE CASCADE,

                                              CONSTRAINT chk_operating_location_latitude
                                                  CHECK (
                                                      latitude IS NULL
                                                          OR latitude BETWEEN -90 AND 90
                                                      ),

                                              CONSTRAINT chk_operating_location_longitude
                                                  CHECK (
                                                      longitude IS NULL
                                                          OR longitude BETWEEN -180 AND 180
                                                      ),

                                              CONSTRAINT chk_operating_location_coordinates
                                                  CHECK (
                                                      (latitude IS NULL AND longitude IS NULL)
                                                          OR
                                                      (latitude IS NOT NULL AND longitude IS NOT NULL)
                                                      )
);

CREATE INDEX idx_provider_operating_locations_city_state
    ON provider_operating_locations (city, state);

CREATE INDEX idx_provider_operating_locations_country
    ON provider_operating_locations (country_code);