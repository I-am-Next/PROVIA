package com.pm.notificationservice.application.service.impl;

import com.pm.notificationservice.application.service.AdminInvitationEmailDeliveryClaimService;
import com.pm.notificationservice.domain.model.AdminInvitationEmailDelivery;
import com.pm.notificationservice.domain.repository.AdminInvitationEmailDeliveryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class AdminInvitationEmailDeliveryClaimServiceImpl
        implements AdminInvitationEmailDeliveryClaimService {

    private final AdminInvitationEmailDeliveryRepository repository;
    private final int batchSize;
    private final long claimTimeoutSeconds;

    public AdminInvitationEmailDeliveryClaimServiceImpl(
            AdminInvitationEmailDeliveryRepository repository,
            @Value("${notification.admin-invitation.delivery.batch-size:20}")
            int batchSize,
            @Value("${notification.admin-invitation.delivery.claim-timeout-seconds:300}")
            long claimTimeoutSeconds
    ) {
        this.repository = repository;
        this.batchSize = batchSize;
        this.claimTimeoutSeconds = claimTimeoutSeconds;
    }

    @Override
    @Transactional
    public List<AdminInvitationEmailDelivery> claimBatch() {

        Instant now = Instant.now();

        repository.recoverStaleClaims(
                now.minus(claimTimeoutSeconds, ChronoUnit.SECONDS)
        );

        List<UUID> ids = repository.claimPendingIds(now, batchSize);

        if (ids.isEmpty()) {
            return List.of();
        }

        List<AdminInvitationEmailDelivery> deliveries =
                repository.findAllById(ids);

        deliveries.forEach(delivery -> delivery.markProcessing(now));

        return repository.saveAll(deliveries);
    }
}
