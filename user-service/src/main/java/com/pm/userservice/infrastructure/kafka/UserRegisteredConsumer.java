package com.pm.userservice.infrastructure.kafka;

import com.pm.contracts.auth.UserRegisteredEvent;
import com.pm.contracts.common.EventEnvelope;
import com.pm.userservice.infrastructure.persistence.UserProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class UserRegisteredConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(UserRegisteredConsumer.class);

    private static final String EXPECTED_EVENT_TYPE =
            "USER_REGISTERED";

    private static final int SUPPORTED_EVENT_VERSION = 1;

    private final UserProfileRepository repository;

    public UserRegisteredConsumer(
            UserProfileRepository repository
    ) {
        this.repository = repository;
    }

    @Transactional
    @KafkaListener(
            topics = "user-registered",
            groupId = "user-service",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(
            EventEnvelope<UserRegisteredEvent> envelope
    ) {

        if (envelope == null || envelope.payload() == null) {
            throw new IllegalArgumentException(
                    "User registration event envelope or payload is missing"
            );
        }

        if (!EXPECTED_EVENT_TYPE.equals(envelope.type())) {
            throw new IllegalArgumentException(
                    "Unexpected event type: " + envelope.type()
            );
        }

        if (envelope.version() != SUPPORTED_EVENT_VERSION) {
            throw new IllegalArgumentException(
                    "Unsupported UserRegisteredEvent envelope version: "
                            + envelope.version()
            );
        }

        UserRegisteredEvent event = envelope.payload();

        if (!EXPECTED_EVENT_TYPE.equals(event.eventType())
                || event.eventVersion() != SUPPORTED_EVENT_VERSION) {
            throw new IllegalArgumentException(
                    "Envelope and UserRegisteredEvent contract versions "
                            + "or types do not match"
            );
        }

        int inserted = repository.insertIfAbsent(
                event.userId(),
                event.email()
        );

        if (inserted == 0) {
            log.debug(
                    "User profile already exists for authUserId={}, eventId={}",
                    event.userId(),
                    event.eventId()
            );

            return;
        }

        log.info(
                "Created user profile for authUserId={}, eventId={}",
                event.userId(),
                event.eventId()
        );
    }
}
