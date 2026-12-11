package com.pm.notificationservice.application.service;

import com.pm.notificationservice.delivery.dto.UserEmailVerificationEmailData;

public interface UserEmailVerificationEmailService {

    void sendVerificationEmail(UserEmailVerificationEmailData data);
}