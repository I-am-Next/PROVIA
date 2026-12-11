package com.pm.searchservice.infrastructure.consumer.catalog;

import com.pm.contracts.catalog.CategoryCreatedEvent;
import com.pm.contracts.catalog.CategoryDeletedEvent;
import com.pm.contracts.catalog.CategoryUpdatedEvent;
import com.pm.contracts.catalog.ServiceItemCreatedEvent;
import com.pm.contracts.catalog.ServiceItemDeletedEvent;
import com.pm.contracts.catalog.ServiceItemUpdatedEvent;
import com.pm.searchservice.domain.model.ProviderSearchDocument;
import com.pm.searchservice.domain.ports.out.ProviderSearchRepository;
import com.pm.searchservice.infrastructure.elasticsearch.CatalogCategorySearchDocumentEntity;
import com.pm.searchservice.infrastructure.elasticsearch.CatalogCategorySearchRepository;
import com.pm.searchservice.infrastructure.elasticsearch.CatalogServiceSearchDocumentEntity;
import com.pm.searchservice.infrastructure.elasticsearch.CatalogServiceSearchRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class CatalogEventHandler {

    private final CatalogCategorySearchRepository categoryRepository;
    private final CatalogServiceSearchRepository serviceRepository;
    private final ProviderSearchRepository providerRepository;

    public CatalogEventHandler(
            CatalogCategorySearchRepository categoryRepository,
            CatalogServiceSearchRepository serviceRepository,
            ProviderSearchRepository providerRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.serviceRepository = serviceRepository;
        this.providerRepository = providerRepository;
    }

    public void handle(CategoryCreatedEvent event) {
        categoryRepository.save(new CatalogCategorySearchDocumentEntity(
                event.categoryId(),
                event.name(),
                event.description(),
                event.active()
        ));
    }

    public void handle(CategoryUpdatedEvent event) {
        categoryRepository.save(new CatalogCategorySearchDocumentEntity(
                event.categoryId(),
                event.name(),
                event.description(),
                event.active()
        ));

        updateServiceCategoryName(event);
        updateProviderCategoryName(event);
    }

    public void handle(CategoryDeletedEvent event) {
        categoryRepository.deleteById(event.categoryId());
    }

    public void handle(ServiceItemCreatedEvent event) {
        String categoryName = getCategoryName(event.categoryId());

        serviceRepository.save(new CatalogServiceSearchDocumentEntity(
                event.serviceItemId(),
                event.name(),
                event.description(),
                event.categoryId(),
                categoryName,
                event.active()
        ));
    }

    public void handle(ServiceItemUpdatedEvent event) {
        String categoryName = getCategoryName(event.categoryId());

        serviceRepository.save(new CatalogServiceSearchDocumentEntity(
                event.serviceItemId(),
                event.name(),
                event.description(),
                event.categoryId(),
                categoryName,
                event.active()
        ));

        updateProviderServiceItem(event, categoryName);
    }

    public void handle(ServiceItemDeletedEvent event) {
        serviceRepository.deleteById(event.serviceItemId());
    }

    private String getCategoryName(UUID categoryId) {
        return categoryRepository.findById(categoryId)
                .map(CatalogCategorySearchDocumentEntity::getCategoryName)
                .orElse(null);
    }

    private void updateServiceCategoryName(CategoryUpdatedEvent event) {
        List<CatalogServiceSearchDocumentEntity> services =
                serviceRepository.findByCategoryId(event.categoryId());

        for (CatalogServiceSearchDocumentEntity service : services) {
            serviceRepository.save(new CatalogServiceSearchDocumentEntity(
                    service.getServiceItemId(),
                    service.getServiceName(),
                    service.getDescription(),
                    service.getCategoryId(),
                    event.name(),
                    service.isActive()
            ));
        }
    }

    private void updateProviderCategoryName(CategoryUpdatedEvent event) {
        List<ProviderSearchDocument> providers =
                providerRepository.findByServiceCategoryId(event.categoryId());

        for (ProviderSearchDocument provider : providers) {
            providerRepository.save(copyProviderWithServices(
                    provider,
                    getUpdatedServices(provider, event)
            ));
        }
    }

    private List<ProviderSearchDocument.ServiceSearchItem> getUpdatedServices(
            ProviderSearchDocument provider,
            CategoryUpdatedEvent event
    ) {
        List<ProviderSearchDocument.ServiceSearchItem> updatedServices =
                new ArrayList<>();

        if (provider.getServices() == null) {
            return updatedServices;
        }

        for (ProviderSearchDocument.ServiceSearchItem service :
                provider.getServices()) {

            if (event.categoryId().equals(service.categoryId())) {
                updatedServices.add(new ProviderSearchDocument.ServiceSearchItem(
                        service.providerServiceId(),
                        service.serviceItemId(),
                        service.serviceName(),
                        service.categoryId(),
                        event.name(),
                        service.price(),
                        service.active(),
                        service.serviceMode()
                ));
            } else {
                updatedServices.add(service);
            }
        }

        return updatedServices;
    }

    private void updateProviderServiceItem(
            ServiceItemUpdatedEvent event,
            String categoryName
    ) {
        List<ProviderSearchDocument> providers =
                providerRepository.findByServiceItemId(event.serviceItemId());

        for (ProviderSearchDocument provider : providers) {
            if (provider.getServices() == null) {
                continue;
            }

            List<ProviderSearchDocument.ServiceSearchItem> updatedServices =
                    new ArrayList<>();

            for (ProviderSearchDocument.ServiceSearchItem service :
                    provider.getServices()) {

                if (event.serviceItemId().equals(service.serviceItemId())) {
                    updatedServices.add(
                            new ProviderSearchDocument.ServiceSearchItem(
                                    service.providerServiceId(),
                                    service.serviceItemId(),
                                    event.name(),
                                    event.categoryId(),
                                    categoryName,
                                    service.price(),
                                    event.active(),
                                    service.serviceMode()
                            )
                    );
                } else {
                    updatedServices.add(service);
                }
            }

            providerRepository.save(
                    copyProviderWithServices(provider, updatedServices)
            );
        }
    }

    private ProviderSearchDocument copyProviderWithServices(
            ProviderSearchDocument provider,
            List<ProviderSearchDocument.ServiceSearchItem> services
    ) {
        return new ProviderSearchDocument(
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
        );
    }
}