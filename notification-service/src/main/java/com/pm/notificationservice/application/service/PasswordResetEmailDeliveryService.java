package com.pm.notificationservice.application.service;

import com.pm.contracts.auth.UserPasswordResetRequestedEvent;

public interface PasswordResetEmailDeliveryService {

    void registerDelivery(UserPasswordResetRequestedEvent event);
}
