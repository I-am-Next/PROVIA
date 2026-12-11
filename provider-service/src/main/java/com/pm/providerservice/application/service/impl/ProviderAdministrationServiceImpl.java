package com.pm.providerservice.application.service.impl;

import com.pm.contracts.provider.ProviderAccountStatusUpdatedEvent;
import com.pm.providerservice.api.dto.request.ProviderAccountActionRequest;
import com.pm.providerservice.api.dto.response.AdminProviderPageResponse;
import com.pm.providerservice.api.dto.response.AdminProviderResponse;
import com.pm.providerservice.api.dto.response.ProviderAccountStatusHistoryResponse;
import com.pm.providerservice.api.dto.response.ProviderVerificationResponse;
import com.pm.providerservice.application.ports.OutboxDomainEventPublisher;
import com.pm.providerservice.application.service.ProviderAdministrationService;
import com.pm.providerservice.application.specification.ProviderProfileSpecifications;
import com.pm.providerservice.domain.ProviderAccountStatusHistory;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderType;
import com.pm.providerservice.repository.ProviderAccountStatusHistoryRepository;
import com.pm.providerservice.repository.ProviderProfileRepository;
import com.pm.providerservice.repository.ProviderVerificationRepository;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ProviderAdministrationServiceImpl
        implements ProviderAdministrationService {

    private static final int MAX_PAGE_SIZE = 100;

    private static final Map<String, String> SORTABLE_FIELDS = Map.of(
            "createdAt", "createdAt",
            "displayName", "displayName",
            "email", "email",
            "averageRating", "averageRating",
            "ratingCount", "ratingCount"
    );

    private final ProviderProfileRepository profileRepository;
    private final ProviderVerificationRepository verificationRepository;
    private final ProviderAccountStatusHistoryRepository historyRepository;
    private final ProviderProfileSpecifications specifications;
    private final OutboxDomainEventPublisher outboxEventPublisher;

    public ProviderAdministrationServiceImpl(
            ProviderProfileRepository profileRepository,
            ProviderVerificationRepository verificationRepository,
            ProviderAccountStatusHistoryRepository historyRepository,
            ProviderProfileSpecifications specifications,
            OutboxDomainEventPublisher outboxEventPublisher
    ) {
        this.profileRepository = profileRepository;
        this.verificationRepository = verificationRepository;
        this.historyRepository = historyRepository;
        this.specifications = specifications;
        this.outboxEventPublisher = outboxEventPublisher;
    }

    @Override
    public AdminProviderPageResponse getProviders(
            String search,
            Boolean accountActive,
            Boolean identityVerified,
            ProviderType providerType,
            String category,
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        validatePagination(page, size);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(resolveDirection(direction), resolveSortProperty(sortBy))
        );

        Page<ProviderProfile> providerPage =
                profileRepository.findAll(
                        specifications.build(
                                search,
                                accountActive,
                                identityVerified,
                                providerType,
                                category
                        ),
                        pageable
                );

        Page<AdminProviderResponse> responsePage =
                providerPage.map(this::toResponse);

        return new AdminProviderPageResponse(
                responsePage.getContent(),
                responsePage.getNumber(),
                responsePage.getSize(),
                responsePage.getTotalElements(),
                responsePage.getTotalPages(),
                responsePage.isFirst(),
                responsePage.isLast()
        );
    }

    @Override
    public AdminProviderResponse getProvider(UUID providerProfileId) {
        return toResponse(findProvider(providerProfileId));
    }

    @Override
    @Transactional
    public AdminProviderResponse suspendAccount(
            UUID providerProfileId,
            UUID adminAccountId,
            ProviderAccountActionRequest request
    ) {
        validateAction(adminAccountId, request);

        ProviderProfile profile = findProvider(providerProfileId);

        if (!profile.isAccountActive()) {
            return toResponse(profile);
        }

        profile.deactivateAccount();
        profileRepository.saveAndFlush(profile);

        recordAccountChange(
                profile,
                false,
                request.normalizedReason(),
                adminAccountId
        );

        return toResponse(profile);
    }

    @Override
    @Transactional
    public AdminProviderResponse reactivateAccount(
            UUID providerProfileId,
            UUID adminAccountId,
            ProviderAccountActionRequest request
    ) {
        validateAction(adminAccountId, request);

        ProviderProfile profile = findProvider(providerProfileId);

        if (profile.isAccountActive()) {
            return toResponse(profile);
        }

        profile.reactivateAccount();
        profileRepository.saveAndFlush(profile);

        recordAccountChange(
                profile,
                true,
                request.normalizedReason(),
                adminAccountId
        );

        return toResponse(profile);
    }

    @Override
    public List<ProviderAccountStatusHistoryResponse> getAccountStatusHistory(
            UUID providerProfileId
    ) {
        findProvider(providerProfileId);

        return historyRepository
                .findAllByProviderProfile_IdOrderByChangedAtDesc(
                        providerProfileId
                )
                .stream()
                .map(ProviderAccountStatusHistoryResponse::from)
                .toList();
    }

    private void recordAccountChange(
            ProviderProfile profile,
            boolean accountActive,
            String reason,
            UUID adminAccountId
    ) {
        ProviderAccountStatusHistory history =
                ProviderAccountStatusHistory.record(
                        profile,
                        accountActive,
                        reason,
                        adminAccountId.toString()
                );

        historyRepository.saveAndFlush(history);

        Long version = profile.getVersion();

        if (version == null) {
            throw new IllegalStateException(
                    "Provider account version was not generated"
            );
        }

        outboxEventPublisher.publish(
                new ProviderAccountStatusUpdatedEvent(
                        UUID.randomUUID(),
                        1,
                        Instant.now(),
                        profile.getId(),
                        accountActive,
                        profile.isAcceptingBookings(),
                        reason,
                        adminAccountId.toString(),
                        version
                )
        );
    }

    private void validateAction(
            UUID adminAccountId,
            ProviderAccountActionRequest request
    ) {
        if (adminAccountId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Administrator identity is required"
            );
        }

        if (request == null
                || request.reason() == null
                || request.reason().isBlank()
                || request.reason().trim().length() < 5
                || request.reason().trim().length() > 1000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A reason between 5 and 1000 characters is required"
            );
        }
    }

    private void validatePagination(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page must be zero or greater and size must be between 1 and "
                            + MAX_PAGE_SIZE
            );
        }
    }

    private String resolveSortProperty(String sortBy) {
        String requested = sortBy == null || sortBy.isBlank()
                ? "createdAt"
                : sortBy.trim();

        String property = SORTABLE_FIELDS.get(requested);

        if (property == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported provider sort field: " + requested
            );
        }

        return property;
    }

    private Sort.Direction resolveDirection(String direction) {
        if (direction == null || direction.isBlank()) {
            return Sort.Direction.DESC;
        }

        try {
            return Sort.Direction.fromString(direction.trim());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sort direction must be ASC or DESC"
            );
        }
    }

    private ProviderProfile findProvider(UUID providerProfileId) {
        if (providerProfileId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provider profile ID is required"
            );
        }

        return profileRepository.findById(providerProfileId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Provider profile was not found"
                ));
    }

    private AdminProviderResponse toResponse(ProviderProfile profile) {
        ProviderVerificationResponse latestVerification =
                verificationRepository
                        .findFirstByProviderProfile_IdOrderBySubmittedAtDesc(
                                profile.getId()
                        )
                        .map(ProviderVerificationResponse::from)
                        .orElse(null);

        return AdminProviderResponse.from(profile, latestVerification);
    }
}