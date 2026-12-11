package com.pm.searchservice.infrastructure.consumer.provider;

import com.pm.contracts.common.DomainEvent;
import com.pm.contracts.provider.ProviderAccountStatusUpdatedEvent;
import com.pm.contracts.provider.ProviderCreatedEvent;
import com.pm.contracts.provider.ProviderDeletedEvent;
import com.pm.contracts.provider.ProviderOperatingLocationDeletedEvent;
import com.pm.contracts.provider.ProviderOperatingLocationUpdatedEvent;
import com.pm.contracts.provider.ProviderUpdatedEvent;
import com.pm.contracts.provider.ProviderUpdatedEventV2;
import org.springframework.stereotype.Component;

@Component
public class ProviderEventTypeResolver {

    public boolean supports(String eventType) {
        return switch (eventType) {
            case "PROVIDER_CREATED",
                 "PROVIDER_UPDATED",
                 "PROVIDER_DELETED",
                 "PROVIDER_OPERATING_LOCATION_UPDATED",
                 "PROVIDER_OPERATING_LOCATION_DELETED",
                 "PROVIDER_ACCOUNT_STATUS_UPDATED" -> true;
            default -> false;
        };
    }

    public Class<? extends DomainEvent> resolve(String eventType) {
        return switch (eventType) {
            case "PROVIDER_CREATED" -> ProviderCreatedEvent.class;
            case "PROVIDER_UPDATED" -> ProviderUpdatedEvent.class;
            case "PROVIDER_DELETED" -> ProviderDeletedEvent.class;
            case "PROVIDER_OPERATING_LOCATION_UPDATED" ->
                    ProviderOperatingLocationUpdatedEvent.class;
            case "PROVIDER_OPERATING_LOCATION_DELETED" ->
                    ProviderOperatingLocationDeletedEvent.class;
            case "PROVIDER_ACCOUNT_STATUS_UPDATED" ->
                    ProviderAccountStatusUpdatedEvent.class;
            default -> throw new IllegalArgumentException(
                    "Unsupported provider event type: " + eventType
            );
        };
    }

    public Class<? extends DomainEvent> resolve(
            String eventType,
            int version
    ) {
        if ("PROVIDER_UPDATED".equals(eventType) && version == 2) {
            return ProviderUpdatedEventV2.class;
        }

        if (version != 1 && !"PROVIDER_UPDATED".equals(eventType)) {
            throw new IllegalArgumentException(
                    "Unsupported provider event version. type="
                            + eventType + ", version=" + version
            );
        }

        return resolve(eventType);
    }
}