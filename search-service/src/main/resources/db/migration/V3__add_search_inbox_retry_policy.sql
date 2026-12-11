ALTER TABLE search_inbox_events
    ADD COLUMN attempt_count INTEGER NOT NULL DEFAULT 0;

ALTER TABLE search_inbox_events
    ADD COLUMN last_error VARCHAR(2000);

ALTER TABLE search_inbox_events
    ADD COLUMN last_failed_at TIMESTAMP WITH TIME ZONE;

ALTER TABLE search_inbox_events
    ADD COLUMN next_attempt_at TIMESTAMP WITH TIME ZONE
        NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX idx_search_inbox_retry_schedule
    ON search_inbox_events (
                            status,
                            next_attempt_at,
                            received_at
        );