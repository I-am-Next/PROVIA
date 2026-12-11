package com.pm.authservice.service;

public interface PasswordResetService {

    void requestPasswordReset(
            String email,
            String sourceIp
    );

    void completePasswordReset(
            String rawToken,
            String newPassword,
            String sourceIp
    );
}