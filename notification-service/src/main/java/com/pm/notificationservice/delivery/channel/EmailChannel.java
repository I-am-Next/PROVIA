package com.pm.notificationservice.delivery.channel;

import com.pm.notificationservice.application.service.EmailDeliveryService;
import com.pm.notificationservice.delivery.exception.EmailDeliveryException;
import com.pm.notificationservice.delivery.template.EmailHtmlRenderer;
import com.pm.notificationservice.domain.model.Notification;
import com.pm.notificationservice.domain.model.NotificationChannelType;
import com.pm.notificationservice.integration.feign.UserProfileResponse;
import com.pm.notificationservice.integration.feign.UserServiceClient;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class EmailChannel implements NotificationChannel {

    private static final Logger log =
            LoggerFactory.getLogger(EmailChannel.class);

    private final EmailDeliveryService emailDeliveryService;
    private final UserServiceClient userServiceClient;
    private final EmailHtmlRenderer emailHtmlRenderer;

    public EmailChannel(
            EmailDeliveryService emailDeliveryService,
            UserServiceClient userServiceClient,
            EmailHtmlRenderer emailHtmlRenderer
    ) {
        this.emailDeliveryService = emailDeliveryService;
        this.userServiceClient = userServiceClient;
        this.emailHtmlRenderer = emailHtmlRenderer;
    }

    @Override
    public NotificationChannelType getChannelType() {
        return NotificationChannelType.EMAIL;
    }

    @Override
    public void send(
            Notification notification,
            String subject,
            String message
    ) {

        if (notification == null) {
            throw new IllegalArgumentException(
                    "Notification is required."
            );
        }

        UserProfileResponse recipientProfile =
                userServiceClient.getUserProfile(
                        notification.getRecipientUserId()
                );

        if (recipientProfile == null
                || !StringUtils.hasText(recipientProfile.email())) {

            log.warn(
                    "Email delivery skipped because no email address was found for recipient {}.",
                    notification.getRecipientUserId()
            );

            throw new EmailDeliveryException(
                    "Unable to resolve the notification recipient's email address."
            );
        }

        String emailSubject = StringUtils.hasText(subject)
                ? subject
                : notification.getTitle();

        if (!StringUtils.hasText(emailSubject)) {
            emailSubject = "Provia Notification";
        }

        String plainTextBody = emailHtmlRenderer.renderPlainText(
                notification
        );

        String htmlBody = emailHtmlRenderer.render(
                notification
        );

        emailDeliveryService.send(
                recipientProfile.email(),
                emailSubject,
                plainTextBody,
                htmlBody
        );

        log.info(
                "Email notification successfully submitted for notification {}.",
                notification.getId()
        );
    }
}
