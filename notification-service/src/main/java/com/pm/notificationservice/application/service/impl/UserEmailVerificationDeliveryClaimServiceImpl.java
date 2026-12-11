package com.pm.notificationservice.application.service.impl;

import com.pm.notificationservice.application.service.UserEmailVerificationDeliveryClaimService;
import com.pm.notificationservice.config.UserEmailVerificationProperties;
import com.pm.notificationservice.domain.model.UserEmailVerificationDelivery;
import com.pm.notificationservice.domain.repository.UserEmailVerificationDeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class UserEmailVerificationDeliveryClaimServiceImpl
        implements UserEmailVerificationDeliveryClaimService {

    private final UserEmailVerificationDeliveryRepository repository;
    private final UserEmailVerificationProperties properties;

    public UserEmailVerificationDeliveryClaimServiceImpl(
            UserEmailVerificationDeliveryRepository repository,
            UserEmailVerificationProperties properties
    ) {
        this.repository = repository;
        this.properties = properties;
    }

    @Override
    @Transactional
    public List<UserEmailVerificationDelivery> claimBatch() {

        Instant now = Instant.now();

        repository.recoverStaleClaims(
                now.minus(
                        properties.delivery().claimTimeoutSeconds(),
                        ChronoUnit.SECONDS
                )
        );

        List<UUID> ids = repository.claimPendingIds(
                now,
                properties.delivery().batchSize()
        );

        if (ids.isEmpty()) {
            return List.of();
        }

        List<UserEmailVerificationDelivery> deliveries =
                repository.findAllById(ids);

        deliveries.forEach(delivery -> delivery.markProcessing(now));

        return repository.saveAll(deliveries);
    }
}
