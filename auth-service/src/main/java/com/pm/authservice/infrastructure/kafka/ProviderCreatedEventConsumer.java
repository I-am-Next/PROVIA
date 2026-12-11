package com.pm.authservice.infrastructure.kafka;

import com.pm.authservice.model.Role;
import com.pm.authservice.model.User;
import com.pm.authservice.repository.UserRepository;
import com.pm.contracts.common.EventEnvelope;
import com.pm.contracts.provider.ProviderCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
public class ProviderCreatedEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(ProviderCreatedEventConsumer.class);

    private static final String EXPECTED_EVENT_TYPE =
            "PROVIDER_CREATED";

    private static final int SUPPORTED_EVENT_VERSION = 1;

    private final UserRepository userRepository;
    private final ProviderRoleGrantInboxRepository inboxRepository;

    public ProviderCreatedEventConsumer(
            UserRepository userRepository,
            ProviderRoleGrantInboxRepository inboxRepository
    ) {
        this.userRepository = userRepository;
        this.inboxRepository = inboxRepository;
    }

    @Transactional
    @KafkaListener(
            topics = "provider-events",
            groupId = "${spring.kafka.consumer.provider-role-group-id:auth-service-provider-role-grant}",
            containerFactory =
                    "providerCreatedEventKafkaListenerContainerFactory"
    )
    public void consume(
            EventEnvelope<ProviderCreatedEvent> envelope
    ) {

        validateEnvelope(envelope);

        ProviderCreatedEvent event = envelope.payload();

        validateEvent(event);

        UUID authUserId;

        try {
            authUserId = UUID.fromString(event.authUserId());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "ProviderCreatedEvent contains an invalid authUserId.",
                    exception
            );
        }

        int inserted = inboxRepository.insertIfAbsent(
                event.eventId(),
                event.providerId(),
                authUserId
        );

        if (inserted == 0) {
            log.info(
                    "ProviderCreatedEvent already processed. eventId={}, authUserId={}",
                    event.eventId(),
                    authUserId
            );

            return;
        }

        User user = userRepository.findById(authUserId)
                .orElseThrow(() -> new IllegalStateException(
                        "Cannot grant PROVIDER role. Auth user does not exist: "
                                + authUserId
                ));

        if (event.email() != null
                && !event.email().isBlank()
                && !user.getEmail().equalsIgnoreCase(
                event.email().trim()
        )) {
            throw new IllegalStateException(
                    "ProviderCreatedEvent email does not match Auth user."
            );
        }

        boolean alreadyProvider = user.hasRole(Role.PROVIDER);

        user.addRole(Role.PROVIDER);

        userRepository.save(user);

        log.info(
                "Provider role {} for authUserId={}, providerId={}, eventId={}",
                alreadyProvider ? "already existed; confirmed" : "granted",
                authUserId,
                event.providerId(),
                event.eventId()
        );
    }

    private void validateEnvelope(
            EventEnvelope<ProviderCreatedEvent> envelope
    ) {

        if (envelope == null || envelope.payload() == null) {
            throw new IllegalArgumentException(
                    "ProviderCreatedEvent envelope or payload is missing."
            );
        }

        if (!EXPECTED_EVENT_TYPE.equals(envelope.type())) {
            throw new IllegalArgumentException(
                    "Unexpected event type: " + envelope.type()
            );
        }

        if (envelope.version() != SUPPORTED_EVENT_VERSION) {
            throw new IllegalArgumentException(
                    "Unsupported ProviderCreatedEvent envelope version: "
                            + envelope.version()
            );
        }
    }

    private void validateEvent(ProviderCreatedEvent event) {

        if (!EXPECTED_EVENT_TYPE.equals(event.eventType())) {
            throw new IllegalArgumentException(
                    "Unexpected ProviderCreatedEvent payload type."
            );
        }

        if (event.eventVersion() != SUPPORTED_EVENT_VERSION) {
            throw new IllegalArgumentException(
                    "Unsupported ProviderCreatedEvent payload version."
            );
        }

        if (event.eventId() == null
                || event.providerId() == null
                || event.authUserId() == null
                || event.authUserId().isBlank()) {
            throw new IllegalArgumentException(
                    "ProviderCreatedEvent is missing required identifiers."
            );
        }

        if (event.email() != null
                && event.email().isBlank()) {
            throw new IllegalArgumentException(
                    "ProviderCreatedEvent email must not be blank."
            );
        }
    }
}