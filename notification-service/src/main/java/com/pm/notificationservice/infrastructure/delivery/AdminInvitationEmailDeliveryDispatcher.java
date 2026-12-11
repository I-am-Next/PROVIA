package com.pm.notificationservice.infrastructure.delivery;

import com.pm.notificationservice.application.service.AdminInvitationEmailDeliveryClaimService;
import com.pm.notificationservice.application.service.AdminInvitationEmailDeliveryProcessor;
import com.pm.notificationservice.application.service.AdminInvitationEmailDeliveryStateService;
import com.pm.notificationservice.domain.model.AdminInvitationEmailDelivery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AdminInvitationEmailDeliveryDispatcher {

    private static final Logger log =
            LoggerFactory.getLogger(AdminInvitationEmailDeliveryDispatcher.class);

    private final AdminInvitationEmailDeliveryClaimService claimService;
    private final AdminInvitationEmailDeliveryProcessor processor;
    private final AdminInvitationEmailDeliveryStateService stateService;

    public AdminInvitationEmailDeliveryDispatcher(
            AdminInvitationEmailDeliveryClaimService claimService,
            AdminInvitationEmailDeliveryProcessor processor,
            AdminInvitationEmailDeliveryStateService stateService
    ) {
        this.claimService = claimService;
        this.processor = processor;
        this.stateService = stateService;
    }

    @Scheduled(
            fixedDelayString = "${notification.admin-invitation.delivery.publish-delay:5000}"
    )
    public void dispatchPendingDeliveries() {

        List<AdminInvitationEmailDelivery> deliveries =
                claimService.claimBatch();

        for (AdminInvitationEmailDelivery delivery : deliveries) {
            try {
                processor.send(delivery);

                stateService.markAcceptedByProvider(delivery.getEventId());

                log.info(
                        "Administrator invitation email accepted by provider. eventId={}, invitationId={}",
                        delivery.getEventId(),
                        delivery.getInvitationId()
                );

            } catch (AdminInvitationEmailDeliveryProcessor.InvitationDeliveryExpiredException ex) {
                stateService.markExpired(delivery.getEventId());

            } catch (IllegalArgumentException ex) {
                log.error(
                        "Permanent administrator invitation email failure. eventId={}, invitationId={}",
                        delivery.getEventId(),
                        delivery.getInvitationId(),
                        ex
                );

                stateService.markPermanentlyFailed(
                        delivery.getEventId(),
                        ex
                );

            } catch (Exception ex) {
                log.error(
                        "Administrator invitation email delivery failed; it will be retried when eligible. eventId={}, invitationId={}",
                        delivery.getEventId(),
                        delivery.getInvitationId(),
                        ex
                );

                try {
                    stateService.markFailed(delivery.getEventId(), ex);
                } catch (Exception stateException) {
                    log.error(
                            "Failed to persist invitation email delivery state. eventId={}",
                            delivery.getEventId(),
                            stateException
                    );
                }
            }
        }
    }
}