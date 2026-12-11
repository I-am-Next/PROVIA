package com.pm.notificationservice.infrastructure.consumer.admin;

import com.pm.contracts.admin.AdminInvitationEmailRequestedEvent;
import com.pm.contracts.admin.AdminInvitationRevokedEvent;
import com.pm.contracts.admin.AdminNotificationEvent;
import com.pm.contracts.common.DomainEvent;
import org.springframework.stereotype.Component;

@Component
public class AdminEventTypeResolver {

    public boolean supports(String eventType) {

        return switch (eventType) {
            case "ADMIN_NOTIFICATION",
                 "ADMIN_INVITATION_EMAIL_REQUESTED",
                 "ADMIN_INVITATION_REVOKED" -> true;

            default -> false;
        };
    }

    public Class<? extends DomainEvent> resolve(String eventType) {

        return switch (eventType) {

            case "ADMIN_NOTIFICATION" ->
                    AdminNotificationEvent.class;

            case "ADMIN_INVITATION_EMAIL_REQUESTED" ->
                    AdminInvitationEmailRequestedEvent.class;

            case "ADMIN_INVITATION_REVOKED" ->
                    AdminInvitationRevokedEvent.class;

            default -> throw new IllegalArgumentException(
                    "Unsupported admin event type: " + eventType
            );
        };
    }
}