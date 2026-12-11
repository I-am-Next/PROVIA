package com.pm.notificationservice.application.service;

import com.pm.contracts.admin.AdminInvitationRevokedEvent;
import com.pm.notificationservice.domain.repository.AdminInvitationEmailDeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminInvitationRevocationEventService {

    private final AdminInvitationEmailDeliveryRepository repository;

    public AdminInvitationRevocationEventService(
            AdminInvitationEmailDeliveryRepository repository
    ) {
        this.repository = repository;
    }

    @Transactional
    public void handle(AdminInvitationRevokedEvent event) {

        if (event == null
                || event.eventId() == null
                || event.aggregateId() == null) {
            throw new IllegalArgumentException(
                    "Administrator invitation revocation event is invalid."
            );
        }

        repository.cancelPendingDeliveries(event.aggregateId());
    }
}