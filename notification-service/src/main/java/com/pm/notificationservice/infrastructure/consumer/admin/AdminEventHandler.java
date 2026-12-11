package com.pm.notificationservice.infrastructure.consumer.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pm.contracts.admin.AdminInvitationEmailRequestedEvent;
import com.pm.contracts.admin.AdminInvitationRevokedEvent;
import com.pm.contracts.admin.AdminNotificationEvent;
import com.pm.contracts.common.EventEnvelope;
import com.pm.notificationservice.application.service.AdminInvitationEmailEventService;
import com.pm.notificationservice.application.service.AdminInvitationRevocationEventService;
import com.pm.notificationservice.application.service.EventProcessingService;
import com.pm.notificationservice.application.service.NotificationCreationService;
import com.pm.notificationservice.infrastructure.consumer.AbstractEventHandler;
import org.springframework.stereotype.Component;

@Component
public class AdminEventHandler extends AbstractEventHandler {

    private final AdminInvitationEmailEventService invitationEmailEventService;
    private final AdminInvitationRevocationEventService revocationEventService;

    public AdminEventHandler(
            ObjectMapper objectMapper,
            NotificationCreationService notificationCreationService,
            EventProcessingService eventProcessingService,
            AdminInvitationEmailEventService invitationEmailEventService,
            AdminInvitationRevocationEventService revocationEventService
    ) {
        super(
                objectMapper,
                notificationCreationService,
                eventProcessingService
        );

        this.invitationEmailEventService = invitationEmailEventService;
        this.revocationEventService = revocationEventService;
    }

    public void handle(EventEnvelope<?> envelope) {

        if (envelope == null || envelope.payload() == null) {
            throw new IllegalArgumentException(
                    "Admin event envelope and payload are required."
            );
        }

        switch (envelope.type()) {

            case "ADMIN_NOTIFICATION" -> {
                AdminNotificationEvent event = convert(
                        envelope.payload(),
                        AdminNotificationEvent.class
                );

                process(
                        event,
                        () -> notificationCreationService
                                .createAdminNotification(event)
                );
            }

            case "ADMIN_INVITATION_EMAIL_REQUESTED" -> {
                AdminInvitationEmailRequestedEvent event = convert(
                        envelope.payload(),
                        AdminInvitationEmailRequestedEvent.class
                );

                process(
                        event,
                        () -> invitationEmailEventService.handle(event)
                );
            }

            case "ADMIN_INVITATION_REVOKED" -> {
                AdminInvitationRevokedEvent event = convert(
                        envelope.payload(),
                        AdminInvitationRevokedEvent.class
                );

                process(
                        event,
                        () -> revocationEventService.handle(event)
                );
            }

            default -> throw new IllegalArgumentException(
                    "Unsupported admin event type: " + envelope.type()
            );
        }
    }
}