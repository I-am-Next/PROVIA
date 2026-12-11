package com.pm.notificationservice.application.service.impl;

import com.pm.notificationservice.application.service.EmailDeliveryService;
import com.pm.notificationservice.application.service.UserEmailVerificationEmailService;
import com.pm.notificationservice.delivery.dto.UserEmailVerificationEmailData;
import com.pm.notificationservice.delivery.template.UserEmailVerificationEmailTemplate;
import org.springframework.stereotype.Service;

@Service
public class UserEmailVerificationEmailServiceImpl
        implements UserEmailVerificationEmailService {

    private final EmailDeliveryService emailDeliveryService;
    private final UserEmailVerificationEmailTemplate emailTemplate;

    public UserEmailVerificationEmailServiceImpl(
            EmailDeliveryService emailDeliveryService,
            UserEmailVerificationEmailTemplate emailTemplate
    ) {
        this.emailDeliveryService = emailDeliveryService;
        this.emailTemplate = emailTemplate;
    }

    @Override
    public void sendVerificationEmail(UserEmailVerificationEmailData data) {

        if (data == null) {
            throw new IllegalArgumentException(
                    "User email verification data is required."
            );
        }

        emailDeliveryService.send(
                data.recipientEmail(),
                emailTemplate.subject(),
                emailTemplate.renderPlainText(data),
                emailTemplate.renderHtml(data)
        );
    }
}