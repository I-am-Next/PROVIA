package com.pm.providerservice.infrastructure.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pm.contracts.provider.ProviderSkillProposalReviewedEvent;
import com.pm.providerservice.application.service.ProviderSkillProposalReviewService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ProviderSkillProposalReviewedEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(
                    ProviderSkillProposalReviewedEventConsumer.class
            );

    private static final String EXPECTED_EVENT_TYPE =
            "PROVIDER_SKILL_PROPOSAL_REVIEWED";

    private final ObjectMapper objectMapper;
    private final ProviderSkillProposalReviewService reviewService;

    public ProviderSkillProposalReviewedEventConsumer(
            ObjectMapper objectMapper,
            ProviderSkillProposalReviewService reviewService
    ) {
        this.objectMapper = objectMapper;
        this.reviewService = reviewService;
    }

    @KafkaListener(
            topics = "${app.kafka.topics.provider-skill-proposal-reviewed:provider-skill-proposal-reviewed}",
            groupId = "${spring.kafka.consumer.group-id:provider-service}"
    )
    public void consume(String message) {

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Provider skill proposal review message is empty"
            );
        }

        try {
            JsonNode envelope = objectMapper.readTree(message);

            if (envelope == null || !envelope.isObject()) {
                throw new IllegalArgumentException(
                        "Invalid provider skill proposal event envelope"
                );
            }

            JsonNode typeNode = envelope.get("type");
            JsonNode versionNode = envelope.get("version");
            JsonNode payloadNode = envelope.get("payload");

            if (typeNode == null
                    || !typeNode.isTextual()
                    || !EXPECTED_EVENT_TYPE.equals(typeNode.asText())) {

                throw new IllegalArgumentException(
                        "Unexpected provider skill proposal event type"
                );
            }

            if (versionNode == null
                    || !versionNode.canConvertToInt()
                    || versionNode.asInt() <= 0) {

                throw new IllegalArgumentException(
                        "Invalid provider skill proposal event version"
                );
            }

            if (payloadNode == null || !payloadNode.isObject()) {
                throw new IllegalArgumentException(
                        "Provider skill proposal event payload is missing"
                );
            }

            ProviderSkillProposalReviewedEvent event =
                    objectMapper.treeToValue(
                            payloadNode,
                            ProviderSkillProposalReviewedEvent.class
                    );

            if (event.eventId() == null
                    || event.proposalId() == null
                    || event.providerId() == null
                    || event.categoryId() == null
                    || event.status() == null) {

                throw new IllegalArgumentException(
                        "Provider skill proposal review event contains "
                                + "missing required fields"
                );
            }

            if (event.eventVersion() != versionNode.asInt()) {
                throw new IllegalArgumentException(
                        "Envelope version does not match payload event version"
                );
            }

            if (!EXPECTED_EVENT_TYPE.equals(event.eventType())) {
                throw new IllegalArgumentException(
                        "Payload event type does not match envelope type"
                );
            }

            reviewService.handleProposalReview(event);

            log.info(
                    "Provider skill proposal review processed. " +
                            "eventId={}, proposalId={}, providerId={}, status={}",
                    event.eventId(),
                    event.proposalId(),
                    event.providerId(),
                    event.status()
            );

        } catch (Exception ex) {

            log.error(
                    "Failed to process provider skill proposal review event",
                    ex
            );

            /*
             * Propagate the exception to Spring Kafka.
             * Do not acknowledge a message whose processing failed.
             */
            throw new IllegalStateException(
                    "Provider skill proposal review processing failed",
                    ex
            );
        }
    }
}
