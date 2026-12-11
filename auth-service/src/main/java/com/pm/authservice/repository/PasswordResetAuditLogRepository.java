package com.pm.authservice.repository;

import com.pm.authservice.model.PasswordResetAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PasswordResetAuditLogRepository
        extends JpaRepository<PasswordResetAuditLog, UUID> {
}
