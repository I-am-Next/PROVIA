CREATE TABLE booking_media_attachments (
                                           booking_id UUID NOT NULL,
                                           media_id VARCHAR(36) NOT NULL,

                                           CONSTRAINT pk_booking_media_attachments
                                               PRIMARY KEY (booking_id, media_id),

                                           CONSTRAINT fk_booking_media_attachments_booking
                                               FOREIGN KEY (booking_id)
                                                   REFERENCES bookings(id)
                                                   ON DELETE CASCADE
);

CREATE INDEX idx_booking_media_attachment_media
    ON booking_media_attachments(media_id);