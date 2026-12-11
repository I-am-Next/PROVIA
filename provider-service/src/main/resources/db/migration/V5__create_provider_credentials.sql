-- ============================================================
-- Provider Service - Provider Qualifications and Certifications
-- Version: V5
-- ============================================================

CREATE TABLE provider_qualifications (
                                         id UUID NOT NULL,
                                         provider_profile_id UUID NOT NULL,
                                         title VARCHAR(255) NOT NULL,
                                         institution VARCHAR(255) NOT NULL,
                                         field_of_study VARCHAR(255),
                                         date_awarded DATE,
                                         evidence_media_id UUID,
                                         verification_status VARCHAR(30) NOT NULL DEFAULT 'NOT_SUBMITTED',
                                         created_at TIMESTAMP WITH TIME ZONE NOT NULL,
                                         updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

                                         CONSTRAINT pk_provider_qualifications
                                             PRIMARY KEY (id),

                                         CONSTRAINT fk_provider_qualifications_provider_profile
                                             FOREIGN KEY (provider_profile_id)
                                                 REFERENCES provider_profiles (id)
                                                 ON DELETE CASCADE,

                                         CONSTRAINT chk_provider_qualifications_verification_status
                                             CHECK (
                                                 verification_status IN (
                                                                         'NOT_SUBMITTED',
                                                                         'PENDING',
                                                                         'VERIFIED',
                                                                         'REJECTED'
                                                     )
                                                 ),

                                         CONSTRAINT chk_provider_qualifications_evidence_status
                                             CHECK (
                                                 (evidence_media_id IS NULL
                                                     AND verification_status = 'NOT_SUBMITTED')
                                                     OR
                                                 (evidence_media_id IS NOT NULL
                                                     AND verification_status <> 'NOT_SUBMITTED')
                                                 )
);

CREATE INDEX idx_provider_qualifications_provider_profile_id
    ON provider_qualifications (provider_profile_id);


CREATE TABLE provider_certifications (
                                         id UUID NOT NULL,
                                         provider_profile_id UUID NOT NULL,
                                         name VARCHAR(255) NOT NULL,
                                         issuing_organization VARCHAR(255) NOT NULL,
                                         certificate_number VARCHAR(150),
                                         date_issued DATE,
                                         expiry_date DATE,
                                         evidence_media_id UUID,
                                         verification_status VARCHAR(30) NOT NULL DEFAULT 'NOT_SUBMITTED',
                                         created_at TIMESTAMP WITH TIME ZONE NOT NULL,
                                         updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

                                         CONSTRAINT pk_provider_certifications
                                             PRIMARY KEY (id),

                                         CONSTRAINT fk_provider_certifications_provider_profile
                                             FOREIGN KEY (provider_profile_id)
                                                 REFERENCES provider_profiles (id)
                                                 ON DELETE CASCADE,

                                         CONSTRAINT chk_provider_certifications_verification_status
                                             CHECK (
                                                 verification_status IN (
                                                                         'NOT_SUBMITTED',
                                                                         'PENDING',
                                                                         'VERIFIED',
                                                                         'REJECTED'
                                                     )
                                                 ),

                                         CONSTRAINT chk_provider_certifications_evidence_status
                                             CHECK (
                                                 (evidence_media_id IS NULL
                                                     AND verification_status = 'NOT_SUBMITTED')
                                                     OR
                                                 (evidence_media_id IS NOT NULL
                                                     AND verification_status <> 'NOT_SUBMITTED')
                                                 ),

                                         CONSTRAINT chk_provider_certifications_dates
                                             CHECK (
                                                 date_issued IS NULL
                                                     OR expiry_date IS NULL
                                                     OR expiry_date >= date_issued
                                                 )
);

CREATE INDEX idx_provider_certifications_provider_profile_id
    ON provider_certifications (provider_profile_id);