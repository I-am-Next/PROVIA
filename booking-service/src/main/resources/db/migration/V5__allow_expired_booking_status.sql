
-- Allow EXPIRED as a valid booking status in status history.

ALTER TABLE booking_status_history
DROP CONSTRAINT booking_status_history_status_check;

ALTER TABLE booking_status_history
    ADD CONSTRAINT booking_status_history_status_check
        CHECK (
            status IN (
                       'REQUESTED',
                       'REJECTED',
                       'EXPIRED',
                       'AWAITING_QUOTE',
                       'QUOTE_SENT',
                       'QUOTE_ACCEPTED',
                       'QUOTE_REJECTED',
                       'PAYMENT_COMPLETED',
                       'MATERIALS_RELEASED',
                       'IN_PROGRESS',
                       'COMPLETED',
                       'COMPLETION_CONFIRMED',
                       'CANCELLED'
                )
            );
