package com.pm.authservice.service;

public interface PasswordResetRateLimitService {

    boolean isRequestAllowed(String normalizedEmail, String sourceIp);

    boolean isCompletionAllowed(String sourceIp);
}
