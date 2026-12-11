-- ============================================================
-- Provider Service - V2
-- Adds delivery mode to individual provider services.
-- ============================================================

ALTER TABLE provider_services
    ADD COLUMN service_mode VARCHAR(20)
        NOT NULL DEFAULT 'ONSITE';

ALTER TABLE provider_services
    ADD CONSTRAINT chk_provider_services_service_mode
        CHECK (
            service_mode IN (
                             'ONSITE',
                             'REMOTE',
                             'BOTH'
                )
            );

COMMENT ON COLUMN provider_services.service_mode
    IS 'Defines how the provider delivers this particular service';
