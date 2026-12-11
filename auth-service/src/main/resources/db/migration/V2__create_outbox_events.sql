CREATE TABLE outbox_events
(
    id              UUID PRIMARY KEY,
    event_id        UUID NOT NULL UNIQUE,
    aggregate_id    UUID NOT NULL,
    aggregate_type  VARCHAR(100) NOT NULL,
    event_type      VARCHAR(150) NOT NULL,
    event_version   INTEGER NOT NULL,
    payload         TEXT NOT NULL,

    status          VARCHAR(30) NOT NULL,
    attempts        INTEGER NOT NULL DEFAULT 0,

    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    next_attempt_at TIMESTAMP WITH TIME ZONE NOT NULL,
    claimed_at      TIMESTAMP WITH TIME ZONE,
    published_at    TIMESTAMP WITH TIME ZONE,

    last_error      TEXT,

    CONSTRAINT chk_outbox_event_version
        CHECK (event_version >= 1),

    CONSTRAINT chk_outbox_attempts
        CHECK (attempts >= 0),

    CONSTRAINT chk_outbox_status
        CHECK (
            status IN (
                       'PENDING',
                       'PROCESSING',
                       'PUBLISHED',
                       'DEAD'
                )
            )
);

CREATE INDEX idx_outbox_pending
    ON outbox_events (next_attempt_at, created_at)
    WHERE status = 'PENDING';

CREATE INDEX idx_outbox_processing_lease
    ON outbox_events (claimed_at)
    WHERE status = 'PROCESSING';
