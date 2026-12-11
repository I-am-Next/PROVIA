package com.pm.authservice.infrastructure.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class OutboxDeliveryService {

    private static final Logger log =
            LoggerFactory.getLogger(OutboxDeliveryService.class);

    private static final String USER_REGISTERED_TOPIC = "user-registered";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OutboxService outboxService;
    private final String verificationTopic;
    private final String passwordResetTopic;

    public OutboxDeliveryService(
            KafkaTemplate<String, String> kafkaTemplate,
            OutboxService outboxService,
            @Value("${auth.kafka.topics.user-email-verification:user-email-verification}")
            String verificationTopic,
            @Value("${auth.kafka.topics.user-password-reset:user-password-reset}")
            String passwordResetTopic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.outboxService = outboxService;
        this.verificationTopic = verificationTopic;
        this.passwordResetTopic = passwordResetTopic;
    }

    public void deliver(
            OutboxClaimService.ClaimedOutboxEvent event
    ) {
        String topic = resolveTopic(event.eventType());

        kafkaTemplate.send(
                topic,
                event.aggregateId().toString(),
                event.payload()
        ).whenComplete((result, exception) -> {

            if (exception == null) {
                try {
                    outboxService.markPublished(event.outboxId());

                    log.info(
                            "Outbox event published: eventId={}, eventType={}, topic={}, partition={}, offset={}",
                            event.eventId(),
                            event.eventType(),
                            topic,
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset()
                    );

                } catch (Exception updateException) {
                    log.error(
                            "Kafka acknowledged event but outbox status update failed. Event may be delivered again: eventId={}",
                            event.eventId(),
                            updateException
                    );
                }

                return;
            }

            log.error(
                    "Outbox event publication failed: eventId={}, topic={}",
                    event.eventId(),
                    topic,
                    exception
            );

            try {
                outboxService.scheduleRetry(
                        event.outboxId(),
                        exception.getMessage()
                );
            } catch (Exception updateException) {
                log.error(
                        "Could not schedule outbox retry: eventId={}",
                        event.eventId(),
                        updateException
                );
            }
        });
    }

    private String resolveTopic(String eventType) {
        return switch (eventType) {
            case "USER_REGISTERED" -> USER_REGISTERED_TOPIC;
            case "USER_EMAIL_VERIFICATION_REQUESTED" -> verificationTopic;
            case "USER_PASSWORD_RESET_REQUESTED" -> passwordResetTopic;
            default -> throw new IllegalArgumentException(
                    "Unsupported Auth outbox event type: " + eventType
            );
        };
    }
}
