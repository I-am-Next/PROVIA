package com.pm.notificationservice.application.service;

import com.pm.notificationservice.domain.model.AdminInvitationEmailDelivery;

import java.util.List;

public interface AdminInvitationEmailDeliveryClaimService {

    List<AdminInvitationEmailDelivery> claimBatch();
}
