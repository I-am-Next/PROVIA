package com.pm.notificationservice.application.service.impl;

import com.pm.notificationservice.application.service.EmailDeliveryService;
import com.pm.notificationservice.application.service.PasswordResetEmailService;
import com.pm.notificationservice.delivery.dto.PasswordResetEmailData;
import com.pm.notificationservice.delivery.template.PasswordResetEmailTemplate;
import org.springframework.stereotype.Service;

@Service
public class PasswordResetEmailServiceImpl
        implements PasswordResetEmailService {

    private final EmailDeliveryService emailDeliveryService;
    private final PasswordResetEmailTemplate emailTemplate;

    public PasswordResetEmailServiceImpl(
            EmailDeliveryService emailDeliveryService,
            PasswordResetEmailTemplate emailTemplate
    ) {
        this.emailDeliveryService = emailDeliveryService;
        this.emailTemplate = emailTemplate;
    }

    @Override
    public void sendPasswordResetEmail(PasswordResetEmailData data) {
        if (data == null) {
            throw new IllegalArgumentException(
                    "Password reset email data is required."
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
