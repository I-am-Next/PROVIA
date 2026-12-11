package com.pm.notificationservice.application.service;

import com.pm.notificationservice.domain.model.PasswordResetEmailDelivery;

import java.util.List;

public interface PasswordResetEmailDeliveryClaimService {

    List<PasswordResetEmailDelivery> claimBatch();
}
