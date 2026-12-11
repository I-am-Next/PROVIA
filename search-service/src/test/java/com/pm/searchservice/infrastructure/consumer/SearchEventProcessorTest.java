package com.pm.searchservice.infrastructure.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pm.contracts.provider.ProviderCreatedEvent;
import com.pm.contracts.provider.ProviderUpdatedEvent;
import com.pm.contracts.provider.ProviderUpdatedEventV2;
import com.pm.searchservice.infrastructure.consumer.catalog.CatalogEventHandler;
import com.pm.searchservice.infrastructure.consumer.catalog.CatalogEventTypeResolver;
import com.pm.searchservice.infrastructure.consumer.provider.ProviderEventHandler;
import com.pm.searchservice.infrastructure.consumer.provider.ProviderEventTypeResolver;
import com.pm.searchservice.infrastructure.consumer.providerservice.ProviderServiceEventHandler;
import com.pm.searchservice.infrastructure.consumer.providerservice.ProviderServiceEventTypeResolver;
import com.pm.searchservice.infrastructure.consumer.rating.RatingEventHandler;
import com.pm.searchservice.infrastructure.consumer.rating.RatingEventTypeResolver;
import com.pm.searchservice.infrastructure.idempotency.EventInboxService;
import com.pm.searchservice.infrastructure.idempotency.InboxEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SearchEventProcessorTest {

    private static final String PROVIDER_TOPIC = "provider-events";
    private static final String PROVIDER_SERVICE_TOPIC =
            "provider-service-events";
    private static final String CATEGORY_TOPIC = "category-events";
    private static final String SERVICE_ITEM_TOPIC = "service-item-events";
    private static final String RATING_TOPIC = "rating-events";

    private static final String PROVIDER_UPDATED = "PROVIDER_UPDATED";

    private static final UUID EVENT_ID =
            UUID.fromString("5578d1b9-51eb-40c0-bf94-5cdd46ab291f");

    private static final UUID PROVIDER_ID =
            UUID.fromString("5c456761-2728-4b32-a2b4-2141e6d270e5");

    private static final UUID PROCESSING_TOKEN =
            UUID.fromString("c34b4b62-6b55-46f2-937d-01f1e6e50f2c");

    @Mock
    private ProviderEventTypeResolver providerResolver;

    @Mock
    private ProviderEventHandler providerHandler;

    @Mock
    private ProviderServiceEventTypeResolver providerServiceResolver;

    @Mock
    private ProviderServiceEventHandler providerServiceHandler;

    @Mock
    private CatalogEventTypeResolver catalogResolver;

    @Mock
    private CatalogEventHandler catalogHandler;

    @Mock
    private RatingEventTypeResolver ratingResolver;

    @Mock
    private RatingEventHandler ratingHandler;

    @Mock
    private EventInboxService inboxService;

    private SearchEventProcessor processor;

    private final ObjectMapper objectMapper =
            new ObjectMapper().findAndRegisterModules();

    @BeforeEach
    void setUp() {

        processor = new SearchEventProcessor(
                objectMapper,
                providerResolver,
                providerHandler,
                providerServiceResolver,
                providerServiceHandler,
                catalogResolver,
                catalogHandler,
                ratingResolver,
                ratingHandler,
                inboxService,
                PROVIDER_TOPIC,
                PROVIDER_SERVICE_TOPIC,
                CATEGORY_TOPIC,
                SERVICE_ITEM_TOPIC,
                RATING_TOPIC
        );
    }

    // ---------------------------------------------------------
    // EXISTING PROVIDER CREATED V1 TESTS
    // ---------------------------------------------------------

    @Test
    void shouldUseCanonicalEventIdAndAggregateIdFromPayload() {

        stubProviderCreatedV1();

        when(inboxService.accept(
                eq(EVENT_ID),
                eq(PROVIDER_TOPIC),
                eq("PROVIDER_CREATED"),
                eq(1),
                eq(PROVIDER_ID),
                anyString()
        )).thenReturn(Optional.of(PROCESSING_TOKEN));

        processor.processFromKafka(
                PROVIDER_TOPIC,
                providerCreatedMessage()
        );

        verify(inboxService).accept(
                eq(EVENT_ID),
                eq(PROVIDER_TOPIC),
                eq("PROVIDER_CREATED"),
                eq(1),
                eq(PROVIDER_ID),
                anyString()
        );

        verify(providerHandler).handle(
                any(ProviderCreatedEvent.class)
        );

        verify(inboxService).markProcessed(
                EVENT_ID,
                PROCESSING_TOKEN
        );
    }

    @Test
    void shouldNotDispatchWhenInboxDeclinesClaim() {

        stubProviderCreatedV1();

        when(inboxService.accept(
                eq(EVENT_ID),
                eq(PROVIDER_TOPIC),
                eq("PROVIDER_CREATED"),
                eq(1),
                eq(PROVIDER_ID),
                anyString()
        )).thenReturn(Optional.empty());

        processor.processFromKafka(
                PROVIDER_TOPIC,
                providerCreatedMessage()
        );

        verifyNoInteractions(providerHandler);

        verify(inboxService, never()).markProcessed(
                any(UUID.class),
                any(UUID.class)
        );
    }

    @Test
    void shouldRejectPayloadWhenEventIdIsMissing() {

        stubProviderCreatedV1();

        String message = """
                {
                  "type": "PROVIDER_CREATED",
                  "version": 1,
                  "payload": {
                    "eventVersion": 1,
                    "occurredAt": "2026-08-13T21:37:43Z",
                    "providerId": "%s"
                  }
                }
                """.formatted(PROVIDER_ID);

        assertThrows(
                RuntimeException.class,
                () -> processor.processFromKafka(
                        PROVIDER_TOPIC,
                        message
                )
        );

        verifyNoInteractions(inboxService, providerHandler);
    }

    @Test
    void shouldRejectEnvelopeAndPayloadVersionMismatch() {

        stubProviderCreatedV1();

        String message = providerCreatedMessage()
                .replace(
                        "\"eventVersion\": 1",
                        "\"eventVersion\": 2"
                );

        assertThrows(
                RuntimeException.class,
                () -> processor.processFromKafka(
                        PROVIDER_TOPIC,
                        message
                )
        );

        verifyNoInteractions(inboxService, providerHandler);
    }

    @Test
    void shouldIgnoreUnsupportedProviderEventType() {

        when(providerResolver.supports("PROVIDER_UNKNOWN"))
                .thenReturn(false);

        String message = providerCreatedMessage()
                .replace(
                        "PROVIDER_CREATED",
                        "PROVIDER_UNKNOWN"
                );

        processor.processFromKafka(
                PROVIDER_TOPIC,
                message
        );

        verifyNoInteractions(inboxService, providerHandler);
    }

    // ---------------------------------------------------------
    // PROVIDER UPDATED V1
    // ---------------------------------------------------------

    @Test
    void shouldProcessProviderUpdatedV1FromKafka() {

        stubProviderUpdatedV1();

        when(inboxService.accept(
                eq(EVENT_ID),
                eq(PROVIDER_TOPIC),
                eq(PROVIDER_UPDATED),
                eq(1),
                eq(PROVIDER_ID),
                anyString()
        )).thenReturn(Optional.of(PROCESSING_TOKEN));

        processor.processFromKafka(
                PROVIDER_TOPIC,
                providerUpdatedV1Message()
        );

        verify(providerResolver).resolve(
                PROVIDER_UPDATED,
                1
        );

        verify(providerHandler).handle(
                any(ProviderUpdatedEvent.class)
        );

        verify(inboxService).markProcessed(
                EVENT_ID,
                PROCESSING_TOKEN
        );
    }

    // ---------------------------------------------------------
    // PROVIDER UPDATED V2 - LIVE KAFKA
    // ---------------------------------------------------------

    @Test
    void shouldProcessProviderUpdatedV2FromKafka() {

        stubProviderUpdatedV2();

        when(inboxService.accept(
                eq(EVENT_ID),
                eq(PROVIDER_TOPIC),
                eq(PROVIDER_UPDATED),
                eq(2),
                eq(PROVIDER_ID),
                anyString()
        )).thenReturn(Optional.of(PROCESSING_TOKEN));

        processor.processFromKafka(
                PROVIDER_TOPIC,
                providerUpdatedV2Message()
        );

        verify(providerResolver).resolve(
                PROVIDER_UPDATED,
                2
        );

        verify(providerHandler).handle(
                argThat((ProviderUpdatedEventV2 event) ->
                        event.eventVersion() == 2
                                && PROVIDER_ID.equals(event.providerId())
                                && Integer.valueOf(12).equals(
                                event.yearsOfExperience()
                        )
                )
        );

        verify(inboxService).markProcessed(
                EVENT_ID,
                PROCESSING_TOKEN
        );
    }

    // ---------------------------------------------------------
    // PROVIDER UPDATED V2 - INBOX REPLAY
    // ---------------------------------------------------------

    @Test
    void shouldDeserializeStoredProviderUpdatedV2UsingInboxVersion() {

        stubProviderUpdatedV2();

        InboxEvent storedEvent = new InboxEvent(
                EVENT_ID,
                PROVIDER_TOPIC,
                PROVIDER_UPDATED,
                2,
                PROVIDER_ID,
                providerUpdatedV2Payload()
        );

        processor.processFromInbox(storedEvent);

        verify(providerResolver).resolve(
                PROVIDER_UPDATED,
                2
        );

        verify(providerHandler).handle(
                argThat((ProviderUpdatedEventV2 event) ->
                        event.eventVersion() == 2
                                && PROVIDER_ID.equals(event.providerId())
                                && Integer.valueOf(12).equals(
                                event.yearsOfExperience()
                        )
                )
        );

        verifyNoInteractions(inboxService);
    }

    @Test
    void shouldRejectStoredInboxPayloadWhenStoredVersionDoesNotMatchPayload() {

        stubProviderUpdatedV1();

        /*
         * The inbox says V1, but the stored payload is V2.
         * Deserialization as V1 must fail version validation.
         */
        InboxEvent storedEvent = new InboxEvent(
                EVENT_ID,
                PROVIDER_TOPIC,
                PROVIDER_UPDATED,
                1,
                PROVIDER_ID,
                providerUpdatedV2Payload()
        );

        assertThrows(
                RuntimeException.class,
                () -> processor.processFromInbox(storedEvent)
        );

        verify(providerResolver).resolve(
                PROVIDER_UPDATED,
                1
        );

        verifyNoInteractions(providerHandler);
    }

    // ---------------------------------------------------------
    // RESOLVER STUBS
    // ---------------------------------------------------------

    private void stubProviderCreatedV1() {

        when(providerResolver.supports("PROVIDER_CREATED"))
                .thenReturn(true);

        doReturn(ProviderCreatedEvent.class)
                .when(providerResolver)
                .resolve("PROVIDER_CREATED", 1);
    }

    private void stubProviderUpdatedV1() {

        when(providerResolver.supports(PROVIDER_UPDATED))
                .thenReturn(true);

        doReturn(ProviderUpdatedEvent.class)
                .when(providerResolver)
                .resolve(PROVIDER_UPDATED, 1);
    }

    private void stubProviderUpdatedV2() {

        when(providerResolver.supports(PROVIDER_UPDATED))
                .thenReturn(true);

        doReturn(ProviderUpdatedEventV2.class)
                .when(providerResolver)
                .resolve(PROVIDER_UPDATED, 2);
    }

    // ---------------------------------------------------------
    // EVENT FIXTURES
    // ---------------------------------------------------------

    private String providerCreatedMessage() {

        return """
                {
                  "type": "PROVIDER_CREATED",
                  "version": 1,
                  "payload": {
                    "eventId": "%s",
                    "eventVersion": 1,
                    "occurredAt": "2026-08-13T21:37:43Z",
                    "providerId": "%s",
                    "authUserId": "auth-user-1",
                    "businessName": "Test Plumbing",
                    "email": "provider@example.com",
                    "category": "Plumbing",
                    "description": "Plumbing services",
                    "phone": "08000000000",
                    "verified": false,
                    "profilePhotoMediaId": null
                  }
                }
                """.formatted(EVENT_ID, PROVIDER_ID);
    }

    private String providerUpdatedV1Message() {

        return """
                {
                  "type": "PROVIDER_UPDATED",
                  "version": 1,
                  "payload": {
                    "eventId": "%s",
                    "eventVersion": 1,
                    "occurredAt": "2026-11-06T10:00:00Z",
                    "providerId": "%s",
                    "authUserId": "auth-user-1",
                    "businessName": "Test Electrical",
                    "email": "provider@example.com",
                    "category": "Electrical",
                    "description": "Electrical services",
                    "phone": "08000000000",
                    "verified": true,
                    "profilePhotoMediaId": null
                  }
                }
                """.formatted(EVENT_ID, PROVIDER_ID);
    }

    private String providerUpdatedV2Message() {

        return """
                {
                  "type": "PROVIDER_UPDATED",
                  "version": 2,
                  "payload": %s
                }
                """.formatted(providerUpdatedV2Payload());
    }

    private String providerUpdatedV2Payload() {

        return """
                {
                  "eventId": "%s",
                  "eventVersion": 2,
                  "occurredAt": "2026-11-06T10:00:00Z",
                  "providerId": "%s",
                  "authUserId": "auth-user-1",
                  "businessName": "Test Electrical",
                  "email": "provider@example.com",
                  "category": "Electrical",
                  "description": "Electrical services",
                  "phone": "08000000000",
                  "verified": true,
                  "profilePhotoMediaId": null,
                  "yearsOfExperience": 12
                }
                """.formatted(EVENT_ID, PROVIDER_ID);
    }
}
