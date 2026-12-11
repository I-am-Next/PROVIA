package com.pm.providerservice.application.service.impl;

import com.pm.providerservice.api.dto.request.UpdateOperatingLocationRequest;
import com.pm.providerservice.api.dto.response.ProviderOperatingLocationResponse;
import com.pm.providerservice.application.mapper.ProviderOperatingLocationEventMapper;
import com.pm.providerservice.application.ports.OutboxDomainEventPublisher;
import com.pm.providerservice.application.service.ProviderOperatingLocationService;
import com.pm.providerservice.domain.ProviderOperatingLocation;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.exception.ProviderProfileNotFoundException;
import com.pm.providerservice.repository.ProviderOperatingLocationRepository;
import com.pm.providerservice.repository.ProviderProfileRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.UUID;

@Service
@Transactional
public class ProviderOperatingLocationServiceImpl
        implements ProviderOperatingLocationService {

    private static final Logger log =
            LoggerFactory.getLogger(ProviderOperatingLocationServiceImpl.class);

    private final ProviderOperatingLocationRepository locationRepository;
    private final ProviderProfileRepository profileRepository;
    private final OutboxDomainEventPublisher eventPublisher;
    private final ProviderOperatingLocationEventMapper eventMapper;

    public ProviderOperatingLocationServiceImpl(
            ProviderOperatingLocationRepository locationRepository,
            ProviderProfileRepository profileRepository,
            OutboxDomainEventPublisher eventPublisher,
            ProviderOperatingLocationEventMapper eventMapper
    ) {
        this.locationRepository = locationRepository;
        this.profileRepository = profileRepository;
        this.eventPublisher = eventPublisher;
        this.eventMapper = eventMapper;

        log.info("ProviderOperatingLocationServiceImpl initialized");
        log.info("Injected OutboxDomainEventPublisher implementation: {}",
                eventPublisher.getClass().getName());
    }

    @Override
    @Transactional(readOnly = true)
    public ProviderOperatingLocationResponse getMyOperatingLocation(
            Jwt jwt
    ) {
        log.debug("Retrieving authenticated provider operating location");

        ProviderProfile profile = getAuthenticatedProvider(jwt);

        ProviderOperatingLocation location =
                locationRepository.findByProviderProfile_Id(profile.getId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Provider operating location not found"
                        ));

        log.info(
                "Operating location retrieved successfully. providerId={}, locationId={}",
                profile.getId(),
                location.getId()
        );

        return toResponse(location);
    }

    @Override
    public ProviderOperatingLocationResponse updateMyOperatingLocation(
            Jwt jwt,
            UpdateOperatingLocationRequest request
    ) {
        log.info("========== OPERATING LOCATION UPDATE STARTED ==========");
        log.info(
                "Transaction active={}, synchronization active={}, transaction name={}",
                TransactionSynchronizationManager.isActualTransactionActive(),
                TransactionSynchronizationManager.isSynchronizationActive(),
                TransactionSynchronizationManager.getCurrentTransactionName()
        );

        try {
            // STEP 1: Validate request
            log.info("STEP 1: Validating operating location request");

            validateRequest(request);

            log.info("Request validation successful");

            // STEP 2: Resolve authenticated provider
            log.info("STEP 2: Resolving authenticated provider");

            ProviderProfile profile = getAuthenticatedProvider(jwt);

            log.info(
                    "Authenticated provider resolved successfully. providerId={}",
                    profile.getId()
            );

            // STEP 3: Check whether an operating location already exists
            log.info(
                    "STEP 3: Checking existing operating location. providerId={}",
                    profile.getId()
            );

            ProviderOperatingLocation location =
                    locationRepository.findByProviderProfile_Id(profile.getId())
                            .orElse(null);

            if (location == null) {
                log.info(
                        "No existing operating location found. Creating new location. providerId={}",
                        profile.getId()
                );

                // STEP 4A: Create new location
                location = new ProviderOperatingLocation(
                        profile,
                        normalizeRequired(request.addressLine1()),
                        normalizeOptional(request.addressLine2()),
                        normalizeRequired(request.city()),
                        normalizeRequired(request.state()),
                        normalizeRequired(request.country()),
                        normalizeCountryCode(request.countryCode()),
                        normalizeOptional(request.postalCode()),
                        normalizeOptional(request.landmark()),
                        request.latitude(),
                        request.longitude()
                );

            } else {
                log.info(
                        "Existing operating location found. Updating location. providerId={}, locationId={}",
                        profile.getId(),
                        location.getId()
                );

                // STEP 4B: Update existing location
                location.updateLocation(
                        normalizeRequired(request.addressLine1()),
                        normalizeOptional(request.addressLine2()),
                        normalizeRequired(request.city()),
                        normalizeRequired(request.state()),
                        normalizeRequired(request.country()),
                        normalizeCountryCode(request.countryCode()),
                        normalizeOptional(request.postalCode()),
                        normalizeOptional(request.landmark()),
                        request.latitude(),
                        request.longitude()
                );
            }

            log.info("STEP 4: Location entity prepared successfully");

            // STEP 5: Persist operating location
            log.info(
                    "STEP 5: Saving operating location. providerId={}",
                    profile.getId()
            );

            ProviderOperatingLocation saved;

            try {
                saved = locationRepository.save(location);

                log.info(
                        "Operating location repository save completed. providerId={}, locationId={}",
                        profile.getId(),
                        saved.getId()
                );

            } catch (RuntimeException exception) {
                log.error(
                        "FAILED at STEP 5: Could not save operating location. providerId={}",
                        profile.getId(),
                        exception
                );
                throw exception;
            }

            // STEP 6: Map domain event
            log.info(
                    "STEP 6: Mapping operating location update event. providerId={}, locationId={}",
                    profile.getId(),
                    saved.getId()
            );

            var event = eventMapper.toUpdatedEvent(saved);

            log.info(
                    "Operating location event created successfully. eventClass={}, eventType={}, aggregateType={}, aggregateId={}",
                    event.getClass().getSimpleName(),
                    event.eventType(),
                    event.aggregateType(),
                    event.aggregateId()
            );

            // STEP 7: Publish event to outbox
            log.info(
                    "STEP 7: Calling OutboxDomainEventPublisher.publish(). providerId={}, locationId={}, eventType={}",
                    profile.getId(),
                    saved.getId(),
                    event.eventType()
            );

            try {
                eventPublisher.publish(event);

                log.info(
                        "OutboxDomainEventPublisher.publish() returned successfully. providerId={}, eventType={}",
                        profile.getId(),
                        event.eventType()
                );

            } catch (RuntimeException exception) {
                log.error(
                        "FAILED at STEP 7: Outbox event publication failed. providerId={}, eventType={}, aggregateId={}",
                        profile.getId(),
                        event.eventType(),
                        event.aggregateId(),
                        exception
                );
                throw exception;
            }

            // STEP 9: Build response
            log.info(
                    "STEP 9: Building operating location response. providerId={}, locationId={}",
                    profile.getId(),
                    saved.getId()
            );

            ProviderOperatingLocationResponse response = toResponse(saved);

            log.info(
                    "Operating location update method completed successfully. providerId={}, locationId={}",
                    profile.getId(),
                    saved.getId()
            );

            log.info("========== OPERATING LOCATION UPDATE FINISHED ==========");

            return response;

        } catch (RuntimeException exception) {
            log.error(
                    "OPERATING LOCATION UPDATE FAILED. transactionActive={}, transactionName={}",
                    TransactionSynchronizationManager.isActualTransactionActive(),
                    TransactionSynchronizationManager.getCurrentTransactionName(),
                    exception
            );

            throw exception;
        }
    }
    @Override
    @Transactional(readOnly = true)
    public ProviderOperatingLocationResponse getPublicOperatingLocation(
            UUID providerProfileId
    ) {
        ProviderOperatingLocation location =
                locationRepository.findByProviderProfile_Id(providerProfileId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Provider operating location not found"
                        ));

        return toResponse(location);
    }

    @Override
    public void deleteMyOperatingLocation(Jwt jwt) {
        log.info("Operating location deletion started");

        ProviderProfile profile = getAuthenticatedProvider(jwt);

        ProviderOperatingLocation location =
                locationRepository.findByProviderProfile_Id(profile.getId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Provider operating location not found"
                        ));

        log.info(
                "Deleting operating location. providerId={}, locationId={}",
                profile.getId(),
                location.getId()
        );

        eventPublisher.publish(
                eventMapper.toDeletedEvent(profile.getId())
        );

        locationRepository.delete(location);

        log.info(
                "Operating location deletion operations completed. providerId={}, locationId={}",
                profile.getId(),
                location.getId()
        );
    }


    private ProviderProfile getAuthenticatedProvider(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null
                || jwt.getSubject().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated user is required"
            );
        }

        return profileRepository.findByAuthUserId(jwt.getSubject())
                .orElseThrow(ProviderProfileNotFoundException::new);
    }

    private void validateRequest(UpdateOperatingLocationRequest request) {
        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Operating location request is required"
            );
        }
    }

    private ProviderOperatingLocationResponse toResponse(
            ProviderOperatingLocation location
    ) {
        return new ProviderOperatingLocationResponse(
                location.getId(),
                location.getAddressLine1(),
                location.getAddressLine2(),
                location.getCity(),
                location.getState(),
                location.getCountry(),
                location.getCountryCode(),
                location.getPostalCode(),
                location.getLandmark(),
                location.getLatitude(),
                location.getLongitude(),
                location.getCreatedAt(),
                location.getUpdatedAt()
        );
    }

    private String normalizeRequired(String value) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A required operating location field is missing"
            );
        }

        return value.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private String normalizeCountryCode(String value) {
        return normalizeRequired(value).toUpperCase(Locale.ROOT);
    }
}
