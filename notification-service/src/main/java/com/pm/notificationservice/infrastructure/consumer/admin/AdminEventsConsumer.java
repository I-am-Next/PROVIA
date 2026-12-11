package com.pm.notificationservice.infrastructure.consumer.admin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pm.contracts.common.DomainEvent;
import com.pm.contracts.common.EventEnvelope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AdminEventsConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(AdminEventsConsumer.class);

    private final ObjectMapper objectMapper;
    private final AdminEventHandler adminEventHandler;
    private final AdminEventTypeResolver eventTypeResolver;

    public AdminEventsConsumer(
            ObjectMapper objectMapper,
            AdminEventHandler adminEventHandler,
            AdminEventTypeResolver eventTypeResolver
    ) {
        this.objectMapper = objectMapper;
        this.adminEventHandler = adminEventHandler;
        this.eventTypeResolver = eventTypeResolver;
    }

    @KafkaListener(
            topics = "${notification.kafka.admin}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(String message) throws Exception {

        log.info("========== ADMIN EVENT RECEIVED ==========");
        log.info("Raw Kafka message: {}", message);

        try {
            JsonNode root = objectMapper.readTree(message);

            JsonNode typeNode = root.get("type");
            JsonNode versionNode = root.get("version");
            JsonNode payloadNode = root.get("payload");

            if (typeNode == null || typeNode.isNull()
                    || versionNode == null || versionNode.isNull()
                    || payloadNode == null || payloadNode.isNull()) {

                throw new IllegalArgumentException(
                        "Admin event must contain type, version and payload."
                );
            }

            String type = typeNode.asText();
            int version = versionNode.asInt();

            log.info(
                    "Detected admin event type={}, version={}",
                    type,
                    version
            );

            if (!eventTypeResolver.supports(type)) {

                log.info(
                        "Ignoring unsupported admin event type={}",
                        type
                );

                return;
            }

            Class<? extends DomainEvent> eventClass =
                    eventTypeResolver.resolve(type);

            DomainEvent event =
                    objectMapper.treeToValue(
                            payloadNode,
                            eventClass
                    );

            EventEnvelope<DomainEvent> envelope =
                    new EventEnvelope<>(
                            type,
                            version,
                            event
                    );

            log.info(
                    "Admin event deserialized successfully. " +
                            "type={}, version={}, payloadClass={}",
                    envelope.type(),
                    envelope.version(),
                    event.getClass().getSimpleName()
            );

            adminEventHandler.handle(envelope);

            log.info(
                    "Admin event processing completed successfully. " +
                            "type={}, eventId={}",
                    type,
                    event.eventId()
            );

        } catch (Exception ex) {

            log.error(
                    "Failed processing admin event. Raw message={}",
                    message,
                    ex
            );

            throw ex;
        }
    }
}