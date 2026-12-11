package com.pm.notificationservice.domain.model;

public enum UserEmailVerificationDeliveryStatus {
    PENDING,
    PROCESSING,
    ACCEPTED_BY_PROVIDER,
    FAILED,
    EXPIRED
}

