package com.pm.notificationservice.application.service;

import java.util.UUID;

public interface AdminInvitationEmailDeliveryStateService {

    void markAcceptedByProvider(UUID eventId);

    void markFailed(UUID eventId, Exception exception);

    void markPermanentlyFailed(UUID eventId, Exception exception);

    void markExpired(UUID eventId);
}