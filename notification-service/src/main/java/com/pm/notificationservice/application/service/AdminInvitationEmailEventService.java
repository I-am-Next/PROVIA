package com.pm.notificationservice.application.service;

import com.pm.contracts.admin.AdminInvitationEmailRequestedEvent;
import org.springframework.stereotype.Service;

@Service
public class AdminInvitationEmailEventService {

    private final AdminInvitationEmailDeliveryService deliveryService;

    public AdminInvitationEmailEventService(
            AdminInvitationEmailDeliveryService deliveryService
    ) {
        this.deliveryService = deliveryService;
    }

    public void handle(AdminInvitationEmailRequestedEvent event) {
        deliveryService.registerDelivery(event);
    }
}
