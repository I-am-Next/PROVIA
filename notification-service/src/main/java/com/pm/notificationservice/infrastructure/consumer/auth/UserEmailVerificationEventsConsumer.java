package com.pm.notificationservice.infrastructure.consumer.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pm.contracts.auth.UserEmailVerificationRequestedEvent;
import com.pm.notificationservice.application.service.UserEmailVerificationDeliveryService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class UserEmailVerificationEventsConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(UserEmailVerificationEventsConsumer.class);

    private static final String EXPECTED_EVENT_TYPE =
            "USER_EMAIL_VERIFICATION_REQUESTED";

    private final ObjectMapper objectMapper;
    private final UserEmailVerificationDeliveryService deliveryService;

    public UserEmailVerificationEventsConsumer(
            ObjectMapper objectMapper,
            UserEmailVerificationDeliveryService deliveryService
    ) {
        this.objectMapper = objectMapper;
        this.deliveryService = deliveryService;
    }

    @KafkaListener(
            topics = "${notification.kafka.user-email-verification}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(ConsumerRecord<String, String> record) throws Exception {

        String topic = record.topic();
        int partition = record.partition();
        long offset = record.offset();

        log.info(
                "Received user email verification event. topic={}, partition={}, offset={}, key={}, messageLength={}",
                topic,
                partition,
                offset,
                record.key(),
                record.value() == null ? 0 : record.value().length()
        );

        if (record.value() == null || record.value().isBlank()) {
            throw new IllegalArgumentException(
                    "Verification event message cannot be empty."
            );
        }

        // Stage 1: Deserialize JSON without attempting to construct
        // EventEnvelope<DomainEvent>.
        JsonNode root;

        try {
            root = objectMapper.readTree(record.value());

            log.debug(
                    "Verification event JSON parsed. topic={}, offset={}",
                    topic,
                    offset
            );

        } catch (Exception exception) {
            log.error(
                    "Failed to parse verification event JSON. topic={}, partition={}, offset={}",
                    topic,
                    partition,
                    offset,
                    exception
            );
            throw exception;
        }

        // Stage 2: Validate envelope metadata and payload.
        JsonNode typeNode = root.path("type");
        JsonNode payloadNode = root.path("payload");

        if (!typeNode.isTextual()
                || !EXPECTED_EVENT_TYPE.equals(typeNode.asText())
                || payloadNode.isMissingNode()
                || payloadNode.isNull()
                || !payloadNode.isObject()) {

            log.error(
                    "Invalid verification event envelope. topic={}, partition={}, offset={}, eventType={}, payloadPresent={}",
                    topic,
                    partition,
                    offset,
                    typeNode.isTextual() ? typeNode.asText() : null,
                    payloadNode.isObject()
            );

            throw new IllegalArgumentException(
                    "Invalid user email verification event envelope."
            );
        }

        log.info(
                "Verification event envelope validated. eventType={}, topic={}, offset={}",
                typeNode.asText(),
                topic,
                offset
        );

        // Stage 3: Convert payload directly into its concrete event type.
        UserEmailVerificationRequestedEvent event;

        try {
            event = objectMapper.treeToValue(
                    payloadNode,
                    UserEmailVerificationRequestedEvent.class
            );

            log.info(
                    "Verification event payload converted. eventId={}, userId={}, recipientEmail={}, expiresAt={}",
                    event.eventId(),
                    event.userId(),
                    event.recipientEmail(),
                    event.expiresAt()
            );

        } catch (Exception exception) {
            log.error(
                    "Failed to convert verification event payload. topic={}, partition={}, offset={}",
                    topic,
                    partition,
                    offset,
                    exception
            );
            throw exception;
        }

        // Stage 4: Persist delivery record.
        try {
            deliveryService.registerDelivery(event);

            log.info(
                    "Verification email delivery registered successfully. eventId={}, userId={}, topic={}, partition={}, offset={}",
                    event.eventId(),
                    event.userId(),
                    topic,
                    partition,
                    offset
            );

        } catch (Exception exception) {
            log.error(
                    "Failed to register verification email delivery. eventId={}, userId={}, topic={}, partition={}, offset={}",
                    event.eventId(),
                    event.userId(),
                    topic,
                    partition,
                    offset,
                    exception
            );
            throw exception;
        }
    }
}
