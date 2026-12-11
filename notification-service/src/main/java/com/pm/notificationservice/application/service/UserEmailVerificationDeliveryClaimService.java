package com.pm.notificationservice.application.service;

import com.pm.notificationservice.domain.model.UserEmailVerificationDelivery;

import java.util.List;

public interface UserEmailVerificationDeliveryClaimService {

    List<UserEmailVerificationDelivery> claimBatch();
}