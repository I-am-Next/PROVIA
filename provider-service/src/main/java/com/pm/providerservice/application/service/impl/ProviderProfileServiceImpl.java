package com.pm.providerservice.application.service.impl;

import com.pm.providerservice.api.dto.*;
import com.pm.providerservice.api.dto.request.UpdateProviderAvailabilityRequest;
import com.pm.providerservice.api.dto.response.ProviderAvailabilityResponse;
import com.pm.providerservice.application.mapper.ProviderEventMapper;
import com.pm.providerservice.application.ports.OutboxDomainEventPublisher;
import com.pm.providerservice.application.service.ProviderProfileService;
import com.pm.providerservice.client.MediaPortfolioClient;
import com.pm.providerservice.client.RatingClient;
import com.pm.providerservice.client.dto.ApiResponse;
import com.pm.providerservice.client.dto.RatingServiceReviewsResponse;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderSkillAssessment;
import com.pm.providerservice.domain.ProviderType;
import com.pm.providerservice.domain.SkillAssessmentStatus;
import com.pm.providerservice.exception.ProviderProfileNotFoundException;
import com.pm.providerservice.repository.ProviderProfileRepository;
import com.pm.providerservice.repository.ProviderSkillAssessmentRepository;

import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProviderProfileServiceImpl
        implements ProviderProfileService {

    private static final Logger log =
            LoggerFactory.getLogger(ProviderProfileServiceImpl.class);

    private final ProviderProfileRepository repository;
    private final RatingClient ratingClient;
    private final MediaPortfolioClient mediaPortfolioClient;
    private final OutboxDomainEventPublisher outboxEventPublisher;
    private final ProviderEventMapper providerEventMapper;
    private final ProviderSkillAssessmentRepository assessmentRepository;

    public ProviderProfileServiceImpl(
            ProviderProfileRepository repository,
            RatingClient ratingClient,
            MediaPortfolioClient mediaPortfolioClient,
            OutboxDomainEventPublisher outboxEventPublisher,
            ProviderEventMapper providerEventMapper,
            ProviderSkillAssessmentRepository assessmentRepository
    ) {
        this.repository = repository;
        this.ratingClient = ratingClient;
        this.mediaPortfolioClient = mediaPortfolioClient;
        this.outboxEventPublisher = outboxEventPublisher;
        this.providerEventMapper = providerEventMapper;
        this.assessmentRepository = assessmentRepository;
    }

    @Override
    public OwnerProviderProfileResponse getMyProfile(Jwt jwt) {
        ProviderProfile profile =
                getProfileByAuthUserId(jwt.getSubject());

        return buildOwnerResponse(profile);
    }

    @Override
    public OwnerProviderProfileResponse createMyProfile(
            Jwt jwt,
            ProviderProfileCreateRequest request
    ) {
        validateRegistrationRequest(request);

        String authUserId = jwt.getSubject();
        String email = jwt.getClaimAsString("email");

        ProviderProfile existing =
                repository.findByAuthUserId(authUserId).orElse(null);

        if (existing != null) {
            return buildOwnerResponse(existing);
        }

        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Authenticated user email is missing"
            );
        }

        ProviderProfile profile = new ProviderProfile(
                authUserId,
                request.providerType(),
                normalize(request.firstName()),
                normalize(request.lastName()),
                normalize(request.displayName()),
                normalize(request.businessName()),
                request.category().trim(),
                email.trim()
        );

        ProviderProfile saved = repository.save(profile);

        outboxEventPublisher.publish(
                providerEventMapper.toCreatedEvent(saved)
        );

        return buildOwnerResponse(saved);
    }

    private void validateRegistrationRequest(
            ProviderProfileCreateRequest request
    ) {
        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Registration request is required"
            );
        }

        if (request.providerType() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provider type is required"
            );
        }

        if (request.category() == null
                || request.category().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Category is required"
            );
        }

        if (request.displayName() == null
                || request.displayName().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Display name is required"
            );
        }

        if (request.providerType() == ProviderType.INDIVIDUAL) {
            if (request.firstName() == null
                    || request.firstName().isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "First name is required for individual providers"
                );
            }

            if (request.lastName() == null
                    || request.lastName().isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Last name is required for individual providers"
                );
            }

            // Individual providers may have an optional
            // business or trading name.
        }

        if (request.providerType() == ProviderType.BUSINESS) {
            if (request.businessName() == null
                    || request.businessName().isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Business name is required for business providers"
                );
            }
        }
    }

    private String normalize(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }

    @Override
    public OwnerProviderProfileResponse updateMyProfile(
            Jwt jwt,
            ProviderProfileUpdateRequest request
    ) {
        ProviderProfile profile =
                getProfileByAuthUserId(jwt.getSubject());

        profile.updateBusinessName(request.businessName());
        profile.updateCategory(request.category());

        outboxEventPublisher.publish(
                providerEventMapper.toUpdatedEvent(profile)
        );

        return buildOwnerResponse(profile);
    }

    @Override
    public OwnerProviderProfileResponse updateProfileDetails(
            Jwt jwt,
            ProviderProfileDetailsUpdateRequest request
    ) {
        ProviderProfile profile =
                getProfileByAuthUserId(jwt.getSubject());

        if (request.description() != null) {
            profile.updateDescription(request.description());
        }

        if (request.yearsOfExperience() != null) {
            profile.updateYearsOfExperience(
                    request.yearsOfExperience()
            );
        }

        if (request.phone() != null) {
            profile.updatePhone(request.phone());
        }

        outboxEventPublisher.publish(
                providerEventMapper.toUpdatedEvent(profile)
        );

        return buildOwnerResponse(profile);
    }

    @Override
    public OwnerProviderProfileResponse updateProfilePhoto(
            Jwt jwt,
            UUID mediaId
    ) {
        ProviderProfile profile =
                getProfileByAuthUserId(jwt.getSubject());

        profile.updateProfilePhoto(mediaId);

        outboxEventPublisher.publish(
                providerEventMapper.toUpdatedEvent(profile)
        );

        return buildOwnerResponse(profile);
    }

    @Override
    public PublicProviderProfileResponse getProvider(UUID id) {
        ProviderProfile profile =
                repository.findById(id)
                        .orElseThrow(ProviderProfileNotFoundException::new);

        List<ProviderSkillAssessment> assessments =
                assessmentRepository
                        .findAllByProviderProfile_IdInAndStatusOrderByCompletedAtDesc(
                                List.of(id),
                                SkillAssessmentStatus.VERIFIED
                        );

        List<String> verifiedSkills = extractVerifiedSkills(assessments);

        return buildPublicResponse(profile, verifiedSkills);
    }

    @Override
    public List<PublicProviderProfileResponse> getPublicProvidersByCategory(
            String category
    ) {
        List<ProviderProfile> profiles;

        if (category == null || category.isBlank()) {
            profiles = repository.findAll();
        } else {
            profiles = repository.findByCategoryIgnoreCase(
                    category.trim()
            );
        }

        if (profiles.isEmpty()) {
            return List.of();
        }

        List<UUID> providerIds = profiles.stream()
                .map(ProviderProfile::getId)
                .toList();

        List<ProviderSkillAssessment> verifiedAssessments =
                assessmentRepository
                        .findAllByProviderProfile_IdInAndStatusOrderByCompletedAtDesc(
                                providerIds,
                                SkillAssessmentStatus.VERIFIED
                        );

        Map<UUID, List<String>> skillsByProvider =
                verifiedAssessments.stream()
                        .collect(Collectors.groupingBy(
                                assessment -> assessment
                                        .getProviderProfile()
                                        .getId(),
                                LinkedHashMap::new,
                                Collectors.flatMapping(
                                        assessment -> assessment
                                                .getAssessedSkills()
                                                .stream(),
                                        Collectors.toCollection(ArrayList::new)
                                )
                        ));

        return profiles.stream()
                .map(profile -> buildPublicResponse(
                        profile,
                        skillsByProvider.getOrDefault(
                                profile.getId(),
                                List.of()
                        ).stream().distinct().toList()
                ))
                .toList();
    }

    @Override
    public OwnerProviderProfileResponse updateIdentity(
            Jwt jwt,
            ProviderIdentityUpdateRequest request
    ) {
        ProviderProfile profile =
                getProfileByAuthUserId(jwt.getSubject());

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Identity update request is required"
            );
        }

        String displayName = normalize(request.displayName());
        String firstName = normalize(request.firstName());
        String lastName = normalize(request.lastName());
        String businessName = normalize(request.businessName());

        if (displayName == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Display name is required"
            );
        }

        if (profile.getProviderType() == ProviderType.INDIVIDUAL) {

            if (firstName == null || lastName == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "First name and last name are required for individual providers"
                );
            }

            // Individual providers may have an optional
            // business or trading name.

        } else if (profile.getProviderType() == ProviderType.BUSINESS) {

            if (businessName == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Business name is required for business providers"
                );
            }
        }

        profile.updateIdentity(
                profile.getProviderType(),
                firstName,
                lastName,
                displayName,
                businessName
        );

        outboxEventPublisher.publish(
                providerEventMapper.toUpdatedEvent(profile)
        );

        return buildOwnerResponse(profile);
    }

    private ProviderProfile getProfileByAuthUserId(String authUserId) {
        return repository.findByAuthUserId(authUserId)
                .orElseThrow(ProviderProfileNotFoundException::new);
    }

    @Override
    public MediaGalleryResponse getPublicPortfolio(
            UUID providerProfileId,
            int page,
            int size
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid portfolio pagination parameters"
            );
        }

        ProviderProfile profile =
                repository.findById(providerProfileId)
                        .orElseThrow(ProviderProfileNotFoundException::new);

        try {
            ApiResponse<MediaGalleryResponse> response =
                    mediaPortfolioClient.getPublicPortfolio(
                            profile.getAuthUserId(),
                            page,
                            size
                    );

            if (response == null
                    || !response.success()
                    || response.data() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Media Service returned an invalid portfolio response"
                );
            }

            return response.data();

        } catch (ResponseStatusException exception) {
            throw exception;

        } catch (Exception exception) {
            log.error(
                    "Unable to retrieve public portfolio for provider profile {}",
                    providerProfileId,
                    exception
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Provider portfolio is temporarily unavailable"
            );
        }
    }


    @Override
    public ProviderReviewsResponse getPublicReviews(
            UUID providerProfileId,
            int page,
            int size
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid review pagination parameters"
            );
        }

        ProviderProfile profile = repository.findById(providerProfileId)
                .orElseThrow(ProviderProfileNotFoundException::new);

        UUID authUserId;

        try {
            authUserId = UUID.fromString(profile.getAuthUserId());
        } catch (IllegalArgumentException exception) {
            log.error(
                    "Invalid authentication identity for provider profile {}",
                    providerProfileId,
                    exception
            );

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Provider authentication identity is invalid"
            );
        }

        try {
            RatingServiceReviewsResponse remoteResponse =
                    ratingClient.getProviderReviews(
                            authUserId,
                            page,
                            size
                    );

            if (remoteResponse == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Rating Service returned an empty reviews response"
                );
            }

            List<PublicProviderReviewResponse> publicReviews =
                    remoteResponse.content() == null
                            ? List.of()
                            : remoteResponse.content().stream()
                            .map(review -> new PublicProviderReviewResponse(
                                    review.id(),
                                    review.reviewerRole(),
                                    review.score(),
                                    review.comment(),
                                    review.createdAt(),
                                    review.updatedAt()
                            ))
                            .toList();

            return new ProviderReviewsResponse(
                    providerProfileId,
                    remoteResponse.averageRating(),
                    remoteResponse.totalRatings(),
                    publicReviews,
                    remoteResponse.page(),
                    remoteResponse.size(),
                    remoteResponse.totalPages(),
                    remoteResponse.totalElements()
            );

        } catch (ResponseStatusException exception) {
            throw exception;

        } catch (Exception exception) {
            log.error(
                    "Unable to retrieve public reviews for provider profile {}",
                    providerProfileId,
                    exception
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Provider reviews are temporarily unavailable"
            );
        }
    }

    @Override
    public ProviderAvailabilityResponse getMyAvailability(Jwt jwt) {

        ProviderProfile profile =
                getProfileByAuthUserId(jwt.getSubject());

        return new ProviderAvailabilityResponse(
                profile.isAcceptingBookings(),
                profile.getAvailabilityUpdatedAt()
        );
    }

    @Override
    @Transactional
    public ProviderAvailabilityResponse updateMyAvailability(
            Jwt jwt,
            UpdateProviderAvailabilityRequest request
    ) {

        if (request == null || request.acceptingBookings() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "acceptingBookings is required"
            );
        }

        ProviderProfile profile =
                getProfileByAuthUserId(jwt.getSubject());

        profile.updateAvailability(request.acceptingBookings());

        return new ProviderAvailabilityResponse(
                profile.isAcceptingBookings(),
                profile.getAvailabilityUpdatedAt()
        );
    }


    /**
     * Builds the authenticated provider profile with the latest
     * rating summary from Rating Service.
     * Falls back to the stored rating snapshot when Rating Service
     * is unavailable.
     */
    private OwnerProviderProfileResponse buildOwnerResponse(
            ProviderProfile profile
    ) {
        var summary = fetchRatingSummary(profile);

        if (summary != null) {
            return OwnerProviderProfileResponse.from(profile, summary);
        }

        return OwnerProviderProfileResponse.from(profile);
    }

    /**
     * Builds the public provider profile with the latest rating
     * summary from Rating Service.
     * Falls back to the stored rating snapshot when Rating Service
     * is unavailable.
     */
    private PublicProviderProfileResponse buildPublicResponse(
            ProviderProfile profile,
            List<String> verifiedSkills
    ) {
        var summary = fetchRatingSummary(profile);

        if (summary != null) {
            return PublicProviderProfileResponse.from(
                    profile,
                    verifiedSkills,
                    summary.averageRating(),
                    Math.toIntExact(summary.totalRatings())
            );
        }

        return PublicProviderProfileResponse.from(
                profile,
                verifiedSkills
        );
    }

    /**
     * Retrieves the provider's rating summary.
     * IMPORTANT:
     * Rating Service identifies the provider by authUserId,
     * not ProviderProfile.id.
     */
    private com.pm.providerservice.client.dto.ProviderRatingSummaryResponse
    fetchRatingSummary(ProviderProfile profile) {
        try {
            UUID authUserId = UUID.fromString(profile.getAuthUserId());

            return ratingClient.getProviderRatingSummary(authUserId);

        } catch (IllegalArgumentException ex) {
            log.error(
                    "Provider auth user ID is not a valid UUID for profile {}. "
                            + "Using stored rating snapshot.",
                    profile.getId(),
                    ex
            );

        } catch (Exception ex) {
            log.warn(
                    "Rating summary unavailable for provider profile {} "
                            + "(auth user {}). Using stored rating snapshot.",
                    profile.getId(),
                    profile.getAuthUserId(),
                    ex
            );
        }

        return null;
    }

    private List<String> extractVerifiedSkills(
            List<ProviderSkillAssessment> assessments
    ) {
        return assessments.stream()
                .flatMap(assessment ->
                        assessment.getAssessedSkills().stream()
                )
                .distinct()
                .toList();
    }
}