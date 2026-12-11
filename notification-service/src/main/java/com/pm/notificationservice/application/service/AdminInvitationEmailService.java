package com.pm.notificationservice.application.service;

import com.pm.notificationservice.delivery.dto.AdminInvitationEmailData;

public interface AdminInvitationEmailService {

    void sendInvitation(AdminInvitationEmailData data);
}