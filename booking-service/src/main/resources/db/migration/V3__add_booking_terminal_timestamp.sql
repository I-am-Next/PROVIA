-- ============================================================
-- BOOKING SERVICE
-- V3: Track when a booking enters a terminal state
-- ============================================================

ALTER TABLE bookings
    ADD COLUMN terminal_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX idx_booking_provider_terminal_at
    ON bookings (provider_user_id, terminal_at);

-- Backfill existing terminal bookings from their status history.
-- Use the most recent timestamp for the current terminal status.
UPDATE bookings b
SET terminal_at = (
    SELECT MAX(h.changed_at)
    FROM booking_status_history h
    WHERE h.booking_id = b.id
      AND h.status = b.status
)
WHERE b.status IN (
                   'REJECTED',
                   'QUOTE_REJECTED',
                   'COMPLETION_CONFIRMED',
                   'CANCELLED'
    );