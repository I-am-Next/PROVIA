package com.pm.authservice.service;

import java.util.UUID;

public interface PasswordResetAuditService {

    void record(
            UUID userId,
            String emailHash,
            String action,
            String outcome,
            String sourceIp
    );
}
