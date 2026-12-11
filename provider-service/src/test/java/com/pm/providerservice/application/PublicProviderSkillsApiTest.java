
package com.pm.providerservice.application;

import com.pm.providerservice.api.dto.PublicProviderProfileResponse;
import com.pm.providerservice.application.mapper.ProviderEventMapper;
import com.pm.providerservice.application.ports.OutboxDomainEventPublisher;
import com.pm.providerservice.application.service.impl.ProviderProfileServiceImpl;
import com.pm.providerservice.client.RatingClient;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderSkillAssessment;
import com.pm.providerservice.domain.SkillAssessmentStatus;
import com.pm.providerservice.domain.SkillAssessmentType;
import com.pm.providerservice.repository.ProviderProfileRepository;
import com.pm.providerservice.repository.ProviderSkillAssessmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PublicProviderSkillsApiTest {

    @Mock
    private ProviderProfileRepository repository;

    @Mock
    private RatingClient ratingClient;

    @Mock
    private OutboxDomainEventPublisher outboxEventPublisher;

    @Mock
    private ProviderEventMapper providerEventMapper;

    @Mock
    private ProviderSkillAssessmentRepository assessmentRepository;

    @InjectMocks
    private ProviderProfileServiceImpl service;

    private UUID providerId;
    private ProviderProfile profile;

    @BeforeEach
    void setUp() {
        providerId = UUID.randomUUID();

        profile = new ProviderProfile(
                "provider-auth-user",
                "Emmanuel Services",
                "Electrical",
                "provider@example.com"
        );

        ReflectionTestUtils.setField(
                profile,
                "id",
                providerId
        );
    }

    private ProviderSkillAssessment verifiedAssessment(
            ProviderProfile provider,
            List<String> skills
    ) {
        ProviderSkillAssessment assessment =
                new ProviderSkillAssessment(
                        provider,
                        SkillAssessmentType.PRACTICAL,
                        skills
                );

        assessment.schedule(
                "admin-auth-user",
                Instant.now().plusSeconds(3600)
        );

        assessment.start();

        assessment.markVerified(
                "Practical assessment passed.",
                List.of()
        );

        return assessment;
    }

    @Test
    void shouldReturnVerifiedSkillsOnPublicProviderProfile() {
        when(repository.findById(providerId))
                .thenReturn(Optional.of(profile));

        when(assessmentRepository
                .findAllByProviderProfile_IdInAndStatusOrderByCompletedAtDesc(
                        List.of(providerId),
                        SkillAssessmentStatus.VERIFIED
                )).thenReturn(List.of(
                verifiedAssessment(
                        profile,
                        List.of(
                                "Electrical Wiring",
                                "Installation"
                        )
                )
        ));

        PublicProviderProfileResponse response =
                service.getProvider(providerId);

        assertTrue(response.skillsVerified());

        assertEquals(
                List.of("Electrical Wiring", "Installation"),
                response.verifiedSkills()
        );

        assertEquals(providerId, response.id());
    }

    @Test
    void shouldReturnEmptySkillsWhenProviderHasNoVerifiedAssessment() {
        when(repository.findById(providerId))
                .thenReturn(Optional.of(profile));

        when(assessmentRepository
                .findAllByProviderProfile_IdInAndStatusOrderByCompletedAtDesc(
                        List.of(providerId),
                        SkillAssessmentStatus.VERIFIED
                )).thenReturn(List.of());

        PublicProviderProfileResponse response =
                service.getProvider(providerId);

        assertFalse(response.skillsVerified());
        assertTrue(response.verifiedSkills().isEmpty());
    }

    @Test
    void shouldAggregateVerifiedSkillsForPublicCategoryResults() {
        UUID secondProviderId = UUID.randomUUID();

        ProviderProfile secondProfile = new ProviderProfile(
                "second-provider-auth-user",
                "Second Services",
                "Electrical",
                "second@example.com"
        );

        ReflectionTestUtils.setField(
                secondProfile,
                "id",
                secondProviderId
        );

        when(repository.findByCategoryIgnoreCase("Electrical"))
                .thenReturn(List.of(profile, secondProfile));

        when(assessmentRepository
                .findAllByProviderProfile_IdInAndStatusOrderByCompletedAtDesc(
                        List.of(providerId, secondProviderId),
                        SkillAssessmentStatus.VERIFIED
                )).thenReturn(List.of(
                verifiedAssessment(
                        profile,
                        List.of(
                                "Electrical Wiring",
                                "Installation"
                        )
                )
        ));

        List<PublicProviderProfileResponse> responses =
                service.getPublicProvidersByCategory("Electrical");

        assertEquals(2, responses.size());

        PublicProviderProfileResponse first =
                responses.stream()
                        .filter(response ->
                                response.id().equals(providerId))
                        .findFirst()
                        .orElseThrow();

        PublicProviderProfileResponse second =
                responses.stream()
                        .filter(response ->
                                response.id().equals(secondProviderId))
                        .findFirst()
                        .orElseThrow();

        assertTrue(first.skillsVerified());

        assertEquals(
                List.of("Electrical Wiring", "Installation"),
                first.verifiedSkills()
        );

        assertFalse(second.skillsVerified());
        assertTrue(second.verifiedSkills().isEmpty());

        verify(assessmentRepository, times(1))
                .findAllByProviderProfile_IdInAndStatusOrderByCompletedAtDesc(
                        List.of(providerId, secondProviderId),
                        SkillAssessmentStatus.VERIFIED
                );
    }

    @Test
    void shouldKeepProfileVerificationIndependentFromSkillsVerification() {
        when(repository.findById(providerId))
                .thenReturn(Optional.of(profile));

        when(assessmentRepository
                .findAllByProviderProfile_IdInAndStatusOrderByCompletedAtDesc(
                        List.of(providerId),
                        SkillAssessmentStatus.VERIFIED
                )).thenReturn(List.of(
                verifiedAssessment(
                        profile,
                        List.of("Electrical Wiring")
                )
        ));

        PublicProviderProfileResponse response =
                service.getProvider(providerId);

        assertFalse(response.verified());
        assertTrue(response.skillsVerified());
    }

    @Test
    void shouldNotExposeAssessmentNotesOrEvidenceInPublicResponse() {
        when(repository.findById(providerId))
                .thenReturn(Optional.of(profile));

        ProviderSkillAssessment assessment =
                verifiedAssessment(
                        profile,
                        List.of("Electrical Wiring")
                );

        when(assessmentRepository
                .findAllByProviderProfile_IdInAndStatusOrderByCompletedAtDesc(
                        List.of(providerId),
                        SkillAssessmentStatus.VERIFIED
                )).thenReturn(List.of(assessment));

        PublicProviderProfileResponse response =
                service.getProvider(providerId);

        assertNotNull(response);

        // Public response exposes verified skill names only.
        assertEquals(
                List.of("Electrical Wiring"),
                response.verifiedSkills()
        );

        assertFalse(response.toString().contains(
                "Practical assessment passed."
        ));

        assertFalse(response.toString().contains(
                "evidenceMediaIds"
        ));
    }
}
