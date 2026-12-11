package com.pm.notificationservice.application.service;

import com.pm.notificationservice.delivery.dto.PasswordResetEmailData;

public interface PasswordResetEmailService {

    void sendPasswordResetEmail(PasswordResetEmailData data);
}
