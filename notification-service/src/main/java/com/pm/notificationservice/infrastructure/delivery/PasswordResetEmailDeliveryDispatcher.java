package com.pm.notificationservice.infrastructure.delivery;

import com.pm.notificationservice.application.service.PasswordResetEmailDeliveryClaimService;
import com.pm.notificationservice.application.service.PasswordResetEmailDeliveryProcessor;
import com.pm.notificationservice.application.service.PasswordResetEmailDeliveryStateService;
import com.pm.notificationservice.domain.model.PasswordResetEmailDelivery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PasswordResetEmailDeliveryDispatcher {

    private static final Logger log =
            LoggerFactory.getLogger(
                    PasswordResetEmailDeliveryDispatcher.class
            );

    private final PasswordResetEmailDeliveryClaimService claimService;
    private final PasswordResetEmailDeliveryProcessor processor;
    private final PasswordResetEmailDeliveryStateService stateService;

    public PasswordResetEmailDeliveryDispatcher(
            PasswordResetEmailDeliveryClaimService claimService,
            PasswordResetEmailDeliveryProcessor processor,
            PasswordResetEmailDeliveryStateService stateService
    ) {
        this.claimService = claimService;
        this.processor = processor;
        this.stateService = stateService;
    }

    @Scheduled(
            fixedDelayString =
                    "${notification.password-reset-email.delivery.publish-delay:5000}"
    )
    public void dispatchPendingDeliveries() {
        List<PasswordResetEmailDelivery> deliveries =
                claimService.claimBatch();

        for (PasswordResetEmailDelivery delivery : deliveries) {
            try {
                processor.send(delivery);

                stateService.markAcceptedByProvider(
                        delivery.getEventId()
                );

                log.info(
                        "Password reset email accepted by provider. eventId={}, userId={}",
                        delivery.getEventId(),
                        delivery.getUserId()
                );

            } catch (PasswordResetEmailDeliveryProcessor
                             .PasswordResetDeliveryExpiredException exception) {

                stateService.markExpired(delivery.getEventId());

            } catch (IllegalArgumentException exception) {

                log.error(
                        "Permanent password reset email failure. eventId={}",
                        delivery.getEventId(),
                        exception
                );

                stateService.markPermanentlyFailed(
                        delivery.getEventId(),
                        exception
                );

            } catch (Exception exception) {

                log.error(
                        "Password reset email delivery failed; retry will be scheduled. eventId={}",
                        delivery.getEventId(),
                        exception
                );

                try {
                    stateService.markFailed(
                            delivery.getEventId(),
                            exception
                    );
                } catch (Exception stateException) {
                    log.error(
                            "Failed to persist password reset email delivery state. eventId={}",
                            delivery.getEventId(),
                            stateException
                    );
                }
            }
        }
    }
}
