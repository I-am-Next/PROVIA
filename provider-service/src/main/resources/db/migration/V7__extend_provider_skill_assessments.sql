ALTER TABLE provider_skill_assessments
    ADD COLUMN assessment_type VARCHAR(40),
    ADD COLUMN outcome VARCHAR(40),
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

-- Existing assessment records are practical assessments.
UPDATE provider_skill_assessments
SET assessment_type = 'PRACTICAL';

-- Existing completed statuses receive corresponding outcomes.
UPDATE provider_skill_assessments
SET outcome = CASE
                  WHEN status = 'VERIFIED' THEN 'PASS'
                  WHEN status = 'REJECTED' THEN 'FAIL'
                  WHEN status = 'REASSESSMENT_REQUIRED'
                      THEN 'NEEDS_REASSESSMENT'
                  ELSE NULL
    END;

ALTER TABLE provider_skill_assessments
    ALTER COLUMN assessment_type SET NOT NULL;

ALTER TABLE provider_skill_assessments
    ADD CONSTRAINT chk_skill_assessment_type
        CHECK (
            assessment_type IN (
                                'PRACTICAL',
                                'PRACTICAL_AND_INTERVIEW',
                                'PRACTICAL_AND_DOCUMENT_REVIEW'
                )
            );

ALTER TABLE provider_skill_assessments
    ADD CONSTRAINT chk_skill_assessment_outcome
        CHECK (
            outcome IS NULL
                OR outcome IN (
                               'PASS',
                               'FAIL',
                               'NEEDS_REASSESSMENT'
                )
            );

ALTER TABLE provider_skill_assessments
    ADD CONSTRAINT chk_skill_assessment_status_outcome
        CHECK (
            (status = 'VERIFIED' AND outcome = 'PASS')
                OR
            (status = 'REJECTED' AND outcome = 'FAIL')
                OR
            (
                status = 'REASSESSMENT_REQUIRED'
                    AND outcome = 'NEEDS_REASSESSMENT'
                )
                OR
            (
                status IN (
                           'PENDING_SCHEDULING',
                           'SCHEDULED',
                           'IN_PROGRESS'
                    )
                    AND outcome IS NULL
                )
            );

-- Each previous assessment can have at most one direct reassessment.
CREATE UNIQUE INDEX uq_skill_assessment_previous
    ON provider_skill_assessments (previous_assessment_id)
    WHERE previous_assessment_id IS NOT NULL;