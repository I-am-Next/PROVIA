package com.pm.notificationservice.infrastructure.delivery;

import com.pm.notificationservice.application.service.UserEmailVerificationDeliveryClaimService;
import com.pm.notificationservice.application.service.UserEmailVerificationDeliveryProcessor;
import com.pm.notificationservice.application.service.UserEmailVerificationDeliveryStateService;
import com.pm.notificationservice.domain.model.UserEmailVerificationDelivery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UserEmailVerificationDeliveryDispatcher {

    private static final Logger log =
            LoggerFactory.getLogger(
                    UserEmailVerificationDeliveryDispatcher.class
            );

    private final UserEmailVerificationDeliveryClaimService claimService;
    private final UserEmailVerificationDeliveryProcessor processor;
    private final UserEmailVerificationDeliveryStateService stateService;

    public UserEmailVerificationDeliveryDispatcher(
            UserEmailVerificationDeliveryClaimService claimService,
            UserEmailVerificationDeliveryProcessor processor,
            UserEmailVerificationDeliveryStateService stateService
    ) {
        this.claimService = claimService;
        this.processor = processor;
        this.stateService = stateService;
    }

    @Scheduled(
            fixedDelayString =
                    "${notification.user-email-verification.publish-delay:5000}"
    )
    public void dispatchPendingDeliveries() {

        List<UserEmailVerificationDelivery> deliveries =
                claimService.claimBatch();

        for (UserEmailVerificationDelivery delivery : deliveries) {
            try {
                processor.send(delivery);

                stateService.markAcceptedByProvider(
                        delivery.getEventId()
                );

                log.info(
                        "User email verification accepted by provider. eventId={}, userId={}",
                        delivery.getEventId(),
                        delivery.getUserId()
                );

            } catch (UserEmailVerificationDeliveryProcessor
                             .VerificationDeliveryExpiredException ex) {

                stateService.markExpired(delivery.getEventId());

            } catch (IllegalArgumentException ex) {

                log.error(
                        "Permanent verification email failure. eventId={}",
                        delivery.getEventId(),
                        ex
                );

                stateService.markPermanentlyFailed(
                        delivery.getEventId(),
                        ex
                );

            } catch (Exception ex) {

                log.error(
                        "Verification email delivery failed; retry will be scheduled. eventId={}",
                        delivery.getEventId(),
                        ex
                );

                try {
                    stateService.markFailed(
                            delivery.getEventId(),
                            ex
                    );
                } catch (Exception stateException) {
                    log.error(
                            "Failed to persist verification email delivery state. eventId={}",
                            delivery.getEventId(),
                            stateException
                    );
                }
            }
        }
    }
}