package com.pm.providerservice.infrastructure.outbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pm.contracts.provider.ProviderUpdatedEventV2;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OutboxEventMapperTest {

    private final ObjectMapper objectMapper =
            new ObjectMapper().findAndRegisterModules();

    private final OutboxEventMapper mapper =
            new OutboxEventMapper(objectMapper);

    @Test
    void shouldSerializeProviderUpdatedV2WithEnvelopeVersionAndExperience()
            throws Exception {

        UUID eventId = UUID.randomUUID();
        UUID providerId = UUID.randomUUID();

        ProviderUpdatedEventV2 event =
                new ProviderUpdatedEventV2(
                        eventId,
                        2,
                        Instant.parse("2026-11-06T10:00:00Z"),
                        providerId,
                        "auth-user-1",
                        "Test Electrical",
                        "provider@example.com",
                        "Electrical",
                        "Electrical services",
                        "08000000000",
                        true,
                        null,
                        12
                );

        String serialized = mapper.toPayload(event);

        JsonNode root = objectMapper.readTree(serialized);

        assertEquals(
                "PROVIDER_UPDATED",
                root.path("type").asText()
        );

        assertEquals(2, root.path("version").asInt());

        JsonNode payload = root.path("payload");

        assertEquals(
                eventId.toString(),
                payload.path("eventId").asText()
        );

        assertEquals(
                2,
                payload.path("eventVersion").asInt()
        );

        assertEquals(
                providerId.toString(),
                payload.path("providerId").asText()
        );

        assertEquals(
                12,
                payload.path("yearsOfExperience").asInt()
        );
    }

    @Test
    void shouldSerializeNullExperienceWithoutChangingEventVersion()
            throws Exception {

        ProviderUpdatedEventV2 event =
                new ProviderUpdatedEventV2(
                        UUID.randomUUID(),
                        2,
                        Instant.parse("2026-11-06T10:00:00Z"),
                        UUID.randomUUID(),
                        "auth-user-1",
                        "Test Electrical",
                        "provider@example.com",
                        "Electrical",
                        "Electrical services",
                        "08000000000",
                        true,
                        null,
                        null
                );

        JsonNode root = objectMapper.readTree(
                mapper.toPayload(event)
        );

        assertEquals(2, root.path("version").asInt());

        JsonNode payload = root.path("payload");

        assertTrue(payload.has("yearsOfExperience"));
        assertTrue(payload.get("yearsOfExperience").isNull());
    }
}
