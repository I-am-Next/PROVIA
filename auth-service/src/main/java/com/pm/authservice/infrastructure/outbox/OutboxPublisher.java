package com.pm.authservice.infrastructure.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OutboxPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxClaimService claimService;
    private final OutboxDeliveryService deliveryService;

    public OutboxPublisher(
            OutboxClaimService claimService,
            OutboxDeliveryService deliveryService
    ) {
        this.claimService = claimService;
        this.deliveryService = deliveryService;
    }

    @Scheduled(fixedDelayString = "${outbox.publisher.fixed-delay:1000}")
    public void publishPendingEvents() {

        try {
            List<OutboxClaimService.ClaimedOutboxEvent> events =
                    claimService.claimPendingEvents();

            if (events.isEmpty()) {
                return;
            }

            log.debug("Claimed {} outbox events", events.size());

            events.forEach(deliveryService::deliver);

        } catch (Exception exception) {
            log.error(
                    "Outbox publishing cycle failed",
                    exception
            );
        }
    }
}
