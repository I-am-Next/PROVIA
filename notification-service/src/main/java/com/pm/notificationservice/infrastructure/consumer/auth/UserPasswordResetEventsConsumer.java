package com.pm.notificationservice.infrastructure.consumer.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pm.contracts.auth.UserPasswordResetRequestedEvent;
import com.pm.notificationservice.application.service.PasswordResetEmailDeliveryService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class UserPasswordResetEventsConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(UserPasswordResetEventsConsumer.class);

    private static final String EXPECTED_EVENT_TYPE =
            "USER_PASSWORD_RESET_REQUESTED";

    private final ObjectMapper objectMapper;
    private final PasswordResetEmailDeliveryService deliveryService;

    public UserPasswordResetEventsConsumer(
            ObjectMapper objectMapper,
            PasswordResetEmailDeliveryService deliveryService
    ) {
        this.objectMapper = objectMapper;
        this.deliveryService = deliveryService;
    }

    @KafkaListener(
            topics = "${notification.kafka.user-password-reset}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(ConsumerRecord<String, String> record)
            throws Exception {

        log.info(
                "Received password reset event. topic={}, partition={}, offset={}, key={}, messageLength={}",
                record.topic(),
                record.partition(),
                record.offset(),
                record.key(),
                record.value() == null ? 0 : record.value().length()
        );

        if (record.value() == null || record.value().isBlank()) {
            throw new IllegalArgumentException(
                    "Password reset event message cannot be empty."
            );
        }

        JsonNode root = objectMapper.readTree(record.value());

        JsonNode typeNode = root.path("type");
        JsonNode payloadNode = root.path("payload");

        if (!typeNode.isTextual()
                || !EXPECTED_EVENT_TYPE.equals(typeNode.asText())
                || !payloadNode.isObject()) {
            throw new IllegalArgumentException(
                    "Invalid password reset event envelope."
            );
        }

        UserPasswordResetRequestedEvent event =
                objectMapper.treeToValue(
                        payloadNode,
                        UserPasswordResetRequestedEvent.class
                );

        deliveryService.registerDelivery(event);

        log.info(
                "Password reset email delivery registered. eventId={}, userId={}, topic={}, partition={}, offset={}",
                event.eventId(),
                event.userId(),
                record.topic(),
                record.partition(),
                record.offset()
        );
    }
}
