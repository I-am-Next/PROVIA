package com.pm.notificationservice.application.service;

import com.pm.contracts.admin.AdminInvitationEmailRequestedEvent;

public interface AdminInvitationEmailDeliveryService {

    void registerDelivery(AdminInvitationEmailRequestedEvent event);
}
