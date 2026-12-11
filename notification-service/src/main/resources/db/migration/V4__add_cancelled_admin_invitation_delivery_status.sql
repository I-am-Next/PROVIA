ALTER TABLE admin_invitation_email_deliveries
DROP CONSTRAINT IF EXISTS chk_admin_invitation_delivery_status;

ALTER TABLE admin_invitation_email_deliveries
    ADD CONSTRAINT chk_admin_invitation_delivery_status
        CHECK (
            status IN (
                       'PENDING',
                       'PROCESSING',
                       'ACCEPTED_BY_PROVIDER',
                       'FAILED',
                       'EXPIRED',
                       'CANCELLED'
                )
            );