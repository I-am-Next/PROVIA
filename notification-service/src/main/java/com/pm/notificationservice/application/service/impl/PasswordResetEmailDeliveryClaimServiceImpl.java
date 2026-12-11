package com.pm.notificationservice.application.service.impl;

import com.pm.notificationservice.application.service.PasswordResetEmailDeliveryClaimService;
import com.pm.notificationservice.config.PasswordResetEmailProperties;
import com.pm.notificationservice.domain.model.PasswordResetEmailDelivery;
import com.pm.notificationservice.domain.repository.PasswordResetEmailDeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class PasswordResetEmailDeliveryClaimServiceImpl
        implements PasswordResetEmailDeliveryClaimService {

    private final PasswordResetEmailDeliveryRepository repository;
    private final PasswordResetEmailProperties properties;

    public PasswordResetEmailDeliveryClaimServiceImpl(
            PasswordResetEmailDeliveryRepository repository,
            PasswordResetEmailProperties properties
    ) {
        this.repository = repository;
        this.properties = properties;
    }

    @Override
    @Transactional
    public List<PasswordResetEmailDelivery> claimBatch() {
        Instant now = Instant.now();

        long claimTimeoutSeconds =
                properties.delivery().claimTimeoutSeconds();

        int maxAttempts =
                properties.delivery().maxAttempts();

        repository.recoverStaleClaims(
                now.minus(claimTimeoutSeconds, ChronoUnit.SECONDS),
                now,
                maxAttempts
        );

        List<UUID> ids = repository.claimPendingIds(
                now,
                properties.delivery().batchSize()
        );

        if (ids.isEmpty()) {
            return List.of();
        }

        List<PasswordResetEmailDelivery> deliveries =
                repository.findAllById(ids);

        deliveries.forEach(delivery -> delivery.markProcessing(now));

        return repository.saveAll(deliveries);
    }
}
