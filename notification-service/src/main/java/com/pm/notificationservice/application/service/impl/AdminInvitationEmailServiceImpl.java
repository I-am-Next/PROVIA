package com.pm.notificationservice.application.service.impl;

import com.pm.notificationservice.application.service.AdminInvitationEmailService;
import com.pm.notificationservice.application.service.EmailDeliveryService;
import com.pm.notificationservice.delivery.dto.AdminInvitationEmailData;
import com.pm.notificationservice.delivery.template.AdminInvitationEmailTemplate;

import org.springframework.stereotype.Service;

@Service
public class AdminInvitationEmailServiceImpl
        implements AdminInvitationEmailService {

    private final EmailDeliveryService emailDeliveryService;
    private final AdminInvitationEmailTemplate emailTemplate;

    public AdminInvitationEmailServiceImpl(
            EmailDeliveryService emailDeliveryService,
            AdminInvitationEmailTemplate emailTemplate
    ) {
        this.emailDeliveryService = emailDeliveryService;
        this.emailTemplate = emailTemplate;
    }

    @Override
    public void sendInvitation(AdminInvitationEmailData data) {

        if (data == null) {
            throw new IllegalArgumentException(
                    "Administrator invitation email data is required."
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