package com.pm.searchservice.infrastructure.consumer.providerservice;

import com.pm.contracts.provider.ProviderServiceCreatedEvent;
import com.pm.contracts.provider.ProviderServiceDeletedEvent;
import com.pm.contracts.provider.ProviderServiceUpdatedEvent;
import com.pm.searchservice.domain.model.ProviderSearchDocument;
import com.pm.searchservice.domain.ports.out.ProviderSearchRepository;
import com.pm.searchservice.infrastructure.elasticsearch.CatalogServiceSearchDocumentEntity;
import com.pm.searchservice.infrastructure.elasticsearch.CatalogServiceSearchRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
public class ProviderServiceEventHandler {

    private static final Set<String> SUPPORTED_SERVICE_MODES =
            Set.of("ONSITE", "REMOTE", "BOTH");

    private final ProviderSearchRepository providerRepository;
    private final CatalogServiceSearchRepository catalogServiceRepository;

    public ProviderServiceEventHandler(
            ProviderSearchRepository providerRepository,
            CatalogServiceSearchRepository catalogServiceRepository
    ) {
        this.providerRepository = providerRepository;
        this.catalogServiceRepository = catalogServiceRepository;
    }

    public void handle(ProviderServiceCreatedEvent event) {
        ServiceUpdateContext context = prepareServiceUpdate(
                event.providerId(),
                event.serviceItemId(),
                event.providerServiceId()
        );

        context.services().add(createServiceSearchItem(
                event.providerServiceId(),
                event.serviceItemId(),
                event.price(),
                event.active(),
                resolveServiceMode(event.eventVersion(), event.serviceMode()),
                context.catalogService()
        ));

        saveProvider(context.provider(), context.services());
    }

    public void handle(ProviderServiceUpdatedEvent event) {
        ServiceUpdateContext context = prepareServiceUpdate(
                event.providerId(),
                event.serviceItemId(),
                event.providerServiceId()
        );

        context.services().add(createServiceSearchItem(
                event.providerServiceId(),
                event.serviceItemId(),
                event.price(),
                event.active(),
                resolveServiceMode(event.eventVersion(), event.serviceMode()),
                context.catalogService()
        ));

        saveProvider(context.provider(), context.services());
    }

    public void handle(ProviderServiceDeletedEvent event) {
        ProviderSearchDocument provider = getProvider(event.providerId());
        List<ProviderSearchDocument.ServiceSearchItem> services =
                getServices(provider);

        removeExistingService(services, event.providerServiceId());
        saveProvider(provider, services);
    }

    private ServiceUpdateContext prepareServiceUpdate(
            UUID providerId,
            UUID serviceItemId,
            UUID providerServiceId
    ) {
        ProviderSearchDocument provider = getProvider(providerId);
        CatalogServiceSearchDocumentEntity catalogService =
                getCatalogService(serviceItemId);

        List<ProviderSearchDocument.ServiceSearchItem> services =
                getServices(provider);

        removeExistingService(services, providerServiceId);

        return new ServiceUpdateContext(provider, catalogService, services);
    }

    private String resolveServiceMode(int eventVersion, String serviceMode) {
        if (eventVersion == 1) {
            return "ONSITE";
        }

        if (eventVersion != 2) {
            throw new IllegalArgumentException(
                    "Unsupported provider service event version: " + eventVersion
            );
        }

        if (serviceMode == null || serviceMode.isBlank()) {
            throw new IllegalArgumentException(
                    "serviceMode is required for provider service event version 2"
            );
        }

        String normalized = serviceMode.trim().toUpperCase();

        if (!SUPPORTED_SERVICE_MODES.contains(normalized)) {
            throw new IllegalArgumentException(
                    "Unsupported provider service mode: " + serviceMode
            );
        }

        return normalized;
    }

    private ProviderSearchDocument getProvider(UUID providerId) {
        return providerRepository.findByProviderId(providerId)
                .orElseThrow(() -> new IllegalStateException(
                        "Provider search document not found: " + providerId
                ));
    }

    private CatalogServiceSearchDocumentEntity getCatalogService(
            UUID serviceItemId
    ) {
        return catalogServiceRepository.findById(serviceItemId)
                .orElseThrow(() -> new IllegalStateException(
                        "Catalog service projection not found: " + serviceItemId
                ));
    }

    private List<ProviderSearchDocument.ServiceSearchItem> getServices(
            ProviderSearchDocument provider
    ) {
        return provider.getServices() == null
                ? new ArrayList<>()
                : new ArrayList<>(provider.getServices());
    }

    private void removeExistingService(
            List<ProviderSearchDocument.ServiceSearchItem> services,
            UUID providerServiceId
    ) {
        services.removeIf(service ->
                service.providerServiceId().equals(providerServiceId)
        );
    }

    private ProviderSearchDocument.ServiceSearchItem createServiceSearchItem(
            UUID providerServiceId,
            UUID serviceItemId,
            BigDecimal price,
            boolean active,
            String serviceMode,
            CatalogServiceSearchDocumentEntity catalogService
    ) {
        return new ProviderSearchDocument.ServiceSearchItem(
                providerServiceId,
                serviceItemId,
                catalogService.getServiceName(),
                catalogService.getCategoryId(),
                catalogService.getCategoryName(),
                price,
                active,
                serviceMode
        );
    }

    private void saveProvider(
            ProviderSearchDocument provider,
            List<ProviderSearchDocument.ServiceSearchItem> services
    ) {
        providerRepository.save(new ProviderSearchDocument(
                provider.getProviderId(),
                provider.getProviderName(),
                provider.getDescription(),
                provider.getYearsOfExperience(),
                provider.getLocation(),
                provider.getAddressLine1(),
                provider.getAddressLine2(),
                provider.getCity(),
                provider.getState(),
                provider.getCountry(),
                provider.getCountryCode(),
                provider.getPostalCode(),
                provider.getLandmark(),
                provider.getLatitude(),
                provider.getLongitude(),
                provider.getRating(),
                provider.getReviewCount(),
                provider.isVerified(),
                provider.getProfilePhotoMediaId(),
                services,
                provider.isAccountActive(),
                provider.getAccountStatusVersion()
        ));
    }

    private record ServiceUpdateContext(
            ProviderSearchDocument provider,
            CatalogServiceSearchDocumentEntity catalogService,
            List<ProviderSearchDocument.ServiceSearchItem> services
    ) {
    }
}