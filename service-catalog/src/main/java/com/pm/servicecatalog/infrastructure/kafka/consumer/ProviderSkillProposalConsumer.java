package com.pm.servicecatalog.infrastructure.kafka.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pm.contracts.common.EventEnvelope;
import com.pm.contracts.provider.ProviderSkillProposedEvent;
import com.pm.servicecatalog.application.service.ProviderSkillProposalIngestionService;
import com.pm.servicecatalog.infrastructure.kafka.CatalogTopics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ProviderSkillProposalConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(ProviderSkillProposalConsumer.class);

    private final ObjectMapper objectMapper;
    private final ProviderSkillProposalIngestionService ingestionService;

    public ProviderSkillProposalConsumer(
            ObjectMapper objectMapper,
            ProviderSkillProposalIngestionService ingestionService
    ) {
        this.objectMapper = objectMapper;
        this.ingestionService = ingestionService;
    }

    @KafkaListener(
            topics = CatalogTopics.PROVIDER_SKILL_PROPOSED,
            containerFactory = "catalogKafkaListenerContainerFactory"
    )
    public void consume(byte[] message) {

        try {
            EventEnvelope<ProviderSkillProposedEvent> envelope =
                    deserialize(message);

            ProviderSkillProposedEvent event = envelope.payload();

            ingestionService.ingest(event);

            log.info(
                    "Provider skill proposal ingested. " +
                            "proposalId={}, providerId={}, categoryId={}",
                    event.proposalId(),
                    event.providerId(),
                    event.categoryId()
            );

        } catch (Exception ex) {
            log.error(
                    "Failed to consume provider skill proposal event",
                    ex
            );

            /*
             * Do not swallow the exception.
             * Spring Kafka must know processing failed so the
             * record is not acknowledged as successfully handled.
             */
            throw new IllegalStateException(
                    "Provider skill proposal ingestion failed",
                    ex
            );
        }
    }

    private EventEnvelope<ProviderSkillProposedEvent> deserialize(
            byte[] message
    ) throws Exception {

        if (message == null || message.length == 0) {
            throw new IllegalArgumentException(
                    "Kafka message cannot be empty"
            );
        }

        JsonNode root = objectMapper.readTree(message);

        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException(
                    "Invalid provider skill proposal envelope"
            );
        }

        JsonNode typeNode = root.get("type");
        JsonNode versionNode = root.get("version");
        JsonNode payloadNode = root.get("payload");

        if (typeNode == null
                || !typeNode.isTextual()
                || !"PROVIDER_SKILL_PROPOSED".equals(typeNode.asText())) {
            throw new IllegalArgumentException(
                    "Unexpected provider skill proposal event type"
            );
        }

        if (versionNode == null || !versionNode.canConvertToInt()) {
            throw new IllegalArgumentException(
                    "Invalid event envelope version"
            );
        }

        if (payloadNode == null || !payloadNode.isObject()) {
            throw new IllegalArgumentException(
                    "Provider skill proposal payload is missing"
            );
        }

        ProviderSkillProposedEvent event =
                objectMapper.treeToValue(
                        payloadNode,
                        ProviderSkillProposedEvent.class
                );

        if (event.eventVersion() != versionNode.asInt()) {
            throw new IllegalArgumentException(
                    "Envelope version does not match event version"
            );
        }

        return new EventEnvelope<>(
                typeNode.asText(),
                versionNode.asInt(),
                event
        );
    }
}