package com.pm.notificationservice.domain.model;

public enum PasswordResetEmailDeliveryStatus {
    PENDING,
    PROCESSING,
    ACCEPTED_BY_PROVIDER,
    FAILED,
    EXPIRED
}
