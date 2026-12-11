
CREATE TABLE password_reset_audit_logs (
                                           id UUID PRIMARY KEY,
                                           user_id UUID,
                                           email_hash VARCHAR(64),
                                           action VARCHAR(48) NOT NULL,
                                           outcome VARCHAR(32) NOT NULL,
                                           source_ip VARCHAR(64),
                                           occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,

                                           CONSTRAINT fk_password_reset_audit_user
                                               FOREIGN KEY (user_id)
                                                   REFERENCES users(id)
                                                   ON DELETE SET NULL
);

CREATE INDEX idx_password_reset_audit_user
    ON password_reset_audit_logs(user_id);

CREATE INDEX idx_password_reset_audit_occurred_at
    ON password_reset_audit_logs(occurred_at);

CREATE INDEX idx_password_reset_audit_action
    ON password_reset_audit_logs(action);