package com.pm.authservice.service;

import com.pm.authservice.model.PasswordResetAuditLog;
import com.pm.authservice.repository.PasswordResetAuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PasswordResetAuditServiceImpl
        implements PasswordResetAuditService {

    private final PasswordResetAuditLogRepository repository;

    public PasswordResetAuditServiceImpl(
            PasswordResetAuditLogRepository repository
    ) {
        this.repository = repository;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(
            UUID userId,
            String emailHash,
            String action,
            String outcome,
            String sourceIp
    ) {
        repository.save(
                PasswordResetAuditLog.create(
                        userId,
                        emailHash,
                        action,
                        outcome,
                        sourceIp
                )
        );
    }
}
