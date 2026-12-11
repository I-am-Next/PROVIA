package com.pm.providerservice.application.mapper;

import com.pm.contracts.provider.ProviderServiceCreatedEvent;
import com.pm.contracts.provider.ProviderServiceDeletedEvent;
import com.pm.contracts.provider.ProviderServiceUpdatedEvent;
import com.pm.providerservice.domain.ProviderService;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class ProviderServiceEventMapper {

    private static final int PROVIDER_SERVICE_EVENT_VERSION = 2;

    public ProviderServiceCreatedEvent toCreatedEvent(
            ProviderService service
    ) {

        return new ProviderServiceCreatedEvent(
                UUID.randomUUID(),
                PROVIDER_SERVICE_EVENT_VERSION,
                Instant.now(),
                service.getId(),
                service.getProviderProfileId(),
                service.getServiceItemId(),
                service.getPrice(),
                service.isActive(),
                service.getServiceMode().name()
        );
    }

    public ProviderServiceUpdatedEvent toUpdatedEvent(
            ProviderService service
    ) {

        return new ProviderServiceUpdatedEvent(
                UUID.randomUUID(),
                PROVIDER_SERVICE_EVENT_VERSION,
                Instant.now(),
                service.getId(),
                service.getProviderProfileId(),
                service.getServiceItemId(),
                service.getPrice(),
                service.isActive(),
                service.getServiceMode().name()
        );
    }

    public ProviderServiceDeletedEvent toDeletedEvent(
            ProviderService service
    ) {

        return new ProviderServiceDeletedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                service.getId(),
                service.getProviderProfileId(),
                service.getServiceItemId()
        );
    }
}
