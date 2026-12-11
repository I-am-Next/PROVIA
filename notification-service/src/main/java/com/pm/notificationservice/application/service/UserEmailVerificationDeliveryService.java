package com.pm.notificationservice.application.service;

import com.pm.contracts.auth.UserEmailVerificationRequestedEvent;

public interface UserEmailVerificationDeliveryService {

    void registerDelivery(UserEmailVerificationRequestedEvent event);
}