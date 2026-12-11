-- Repair terminal bookings that were not assigned terminal_at
-- because they had no matching status-history record during V3.

UPDATE bookings b
SET terminal_at = COALESCE(
        (
            SELECT MAX(h.changed_at)
            FROM booking_status_history h
            WHERE h.booking_id = b.id
              AND h.status = b.status
        ),
        b.updated_at
                  )
WHERE b.terminal_at IS NULL
  AND b.status IN (
                   'REJECTED',
                   'QUOTE_REJECTED',
                   'COMPLETION_CONFIRMED',
                   'CANCELLED'
    );
