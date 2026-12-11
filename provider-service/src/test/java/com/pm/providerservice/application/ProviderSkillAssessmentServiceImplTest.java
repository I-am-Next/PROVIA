package com.pm.providerservice.application;

import com.pm.contracts.common.DomainEvent;
import com.pm.providerservice.application.ports.OutboxDomainEventPublisher;
import com.pm.providerservice.application.service.impl.ProviderSkillAssessmentServiceImpl;
import com.pm.providerservice.client.MediaValidationClient;
import com.pm.providerservice.domain.*;
import com.pm.providerservice.exception.ProviderProfileNotFoundException;
import com.pm.providerservice.repository.ProviderProfileRepository;
import com.pm.providerservice.repository.ProviderSkillAssessmentRepository;
import com.pm.providerservice.repository.ProviderSkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProviderSkillAssessmentServiceImplTest {

    @Mock
    private ProviderSkillAssessmentRepository assessmentRepository;

    @Mock
    private ProviderProfileRepository profileRepository;

    @Mock
    private ProviderSkillRepository providerSkillRepository;

    @Mock
    private MediaValidationClient mediaValidationClient;

    @Mock
    private OutboxDomainEventPublisher outboxEventPublisher;

    @InjectMocks
    private ProviderSkillAssessmentServiceImpl service;

    private UUID providerId;
    private UUID assessmentId;
    private UUID providerSkillId;
    private UUID catalogueSkillId;
    private UUID categoryId;

    private ProviderProfile profile;
    private ProviderSkill providerSkill;

    private Jwt providerJwt;
    private Jwt adminJwt;

    @BeforeEach
    void setUp() {
        providerId = UUID.randomUUID();
        assessmentId = UUID.randomUUID();
        providerSkillId = UUID.randomUUID();
        catalogueSkillId = UUID.randomUUID();
        categoryId = UUID.randomUUID();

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

        providerJwt = Jwt.withTokenValue("provider-token")
                .subject("provider-auth-user")
                .header("alg", "none")
                .build();

        adminJwt = Jwt.withTokenValue("admin-token")
                .subject("admin-auth-user")
                .header("alg", "none")
                .build();

        providerSkill = createProviderSkillFixture();

        /*
         * Simulate persistence returning the same assessment.
         */
        lenient().when(assessmentRepository.save(
                any(ProviderSkillAssessment.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        /*
         * Simulate the database assigning an ID when an assessment
         * is persisted.
         */
        lenient().when(assessmentRepository.saveAndFlush(
                any(ProviderSkillAssessment.class)
        )).thenAnswer(invocation -> {
            ProviderSkillAssessment assessment =
                    invocation.getArgument(0);

            if (assessment.getId() == null) {
                ReflectionTestUtils.setField(
                        assessment,
                        "id",
                        UUID.randomUUID()
                );
            }

            return assessment;
        });
    }

    /**
     * Create a valid registered provider skill using the actual
     * domain factory.
     */
    private ProviderSkill createProviderSkillFixture() {
        ProviderSkill skill = ProviderSkill.registered(
                profile,
                categoryId,
                catalogueSkillId,
                "Electrical wiring and installation"
        );

        ReflectionTestUtils.setField(
                skill,
                "id",
                providerSkillId
        );

        return skill;
    }

    private void mockProviderSkillLookup() {
        when(providerSkillRepository
                .findAllByIdInAndProviderProfile_Id(
                        List.of(providerSkillId),
                        providerId
                ))
                .thenReturn(List.of(providerSkill));
    }

    /**
     * Legacy assessment fixture retained for testing the existing
     * administrative assessment lifecycle.
     */
    private ProviderSkillAssessment newAssessment() {
        ProviderSkillAssessment assessment =
                ProviderSkillAssessment.forProviderSkills(
                        profile,
                        SkillAssessmentType.PRACTICAL,
                        List.of(providerSkill)
                );

        ReflectionTestUtils.setField(
                assessment,
                "id",
                assessmentId
        );

        return assessment;
    }

    private ProviderSkillAssessment inProgressAssessment() {
        ProviderSkillAssessment assessment = newAssessment();

        assessment.schedule(
                "admin-auth-user",
                Instant.now().plusSeconds(3600)
        );

        assessment.start();

        return assessment;
    }

    private DomainEvent capturePublishedEvent() {
        ArgumentCaptor<DomainEvent> captor =
                ArgumentCaptor.forClass(DomainEvent.class);

        verify(outboxEventPublisher, atLeastOnce())
                .publish(captor.capture());

        return captor.getAllValues().get(0);
    }

    // ---------------------------------------------------------
    // PROVIDER ASSESSMENT REQUEST
    // ---------------------------------------------------------

    @Test
    void shouldRejectRequestWhenProviderProfileDoesNotExist() {
        when(profileRepository.findByAuthUserId(
                "provider-auth-user"
        )).thenReturn(Optional.empty());

        assertThrows(
                ProviderProfileNotFoundException.class,
                () -> service.requestAssessment(
                        providerJwt,
                        SkillAssessmentType.PRACTICAL,
                        List.of(providerSkillId)
                )
        );

        verify(assessmentRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(outboxEventPublisher);
        verifyNoInteractions(providerSkillRepository);
    }

    @Test
    void shouldRequestAssessmentAndPublishRequestedEvent() {
        when(profileRepository.findByAuthUserId(
                "provider-auth-user"
        )).thenReturn(Optional.of(profile));

        mockProviderSkillLookup();

        ProviderSkillAssessment result =
                service.requestAssessment(
                        providerJwt,
                        SkillAssessmentType.PRACTICAL,
                        List.of(providerSkillId)
                );

        assertNotNull(result.getId());

        assertEquals(
                SkillAssessmentStatus.PENDING_SCHEDULING,
                result.getStatus()
        );

        assertEquals(
                SkillAssessmentType.PRACTICAL,
                result.getAssessmentType()
        );

        assertEquals(
                List.of(providerSkillId),
                result.getProviderSkills()
                        .stream()
                        .map(ProviderSkill::getId)
                        .toList()
        );

        verify(providerSkillRepository)
                .findAllByIdInAndProviderProfile_Id(
                        List.of(providerSkillId),
                        providerId
                );

        verify(assessmentRepository).saveAndFlush(result);

        DomainEvent event = capturePublishedEvent();

        assertEquals(
                "SKILL_ASSESSMENT_REQUESTED",
                event.eventType()
        );

        assertEquals(
                result.getId(),
                event.aggregateId()
        );
    }

    // ---------------------------------------------------------
    // PROVIDER ASSESSMENT READ OPERATIONS
    // ---------------------------------------------------------

    @Test
    void shouldReturnAuthenticatedProvidersAssessments() {
        ProviderSkillAssessment assessment = newAssessment();

        when(profileRepository.findByAuthUserId(
                "provider-auth-user"
        )).thenReturn(Optional.of(profile));

        when(assessmentRepository
                .findAllByProviderProfile_IdOrderByCreatedAtDesc(
                        providerId
                )).thenReturn(List.of(assessment));

        List<ProviderSkillAssessment> result =
                service.getMyAssessments(providerJwt);

        assertEquals(1, result.size());

        assertEquals(
                assessmentId,
                result.get(0).getId()
        );
    }

    @Test
    void shouldNotReturnAnotherProvidersAssessment() {
        when(profileRepository.findByAuthUserId(
                "provider-auth-user"
        )).thenReturn(Optional.of(profile));

        when(assessmentRepository.findByIdAndProviderProfile_Id(
                assessmentId,
                providerId
        )).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getMyAssessment(
                        providerJwt,
                        assessmentId
                )
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );
    }

    // ---------------------------------------------------------
    // ADMIN ASSESSMENT SCHEDULING
    // ---------------------------------------------------------

    @Test
    void shouldScheduleAssessmentAndPublishScheduledEvent() {
        ProviderSkillAssessment assessment = newAssessment();

        when(assessmentRepository.findByIdForUpdate(assessmentId))
                .thenReturn(Optional.of(assessment));

        ProviderSkillAssessment result =
                service.scheduleAssessment(
                        adminJwt,
                        assessmentId,
                        Instant.now().plusSeconds(3600)
                );

        assertEquals(
                SkillAssessmentStatus.SCHEDULED,
                result.getStatus()
        );

        assertEquals(
                "admin-auth-user",
                result.getAssessorUserId()
        );

        DomainEvent event = capturePublishedEvent();

        assertEquals(
                "SKILL_ASSESSMENT_SCHEDULED",
                event.eventType()
        );

        assertEquals(
                assessmentId,
                event.aggregateId()
        );
    }

    // ---------------------------------------------------------
    // ADMIN ASSESSMENT START
    // ---------------------------------------------------------

    @Test
    void shouldStartAssessmentAndPublishStartedEvent() {
        ProviderSkillAssessment assessment = newAssessment();

        assessment.schedule(
                "admin-auth-user",
                Instant.now().plusSeconds(3600)
        );

        when(assessmentRepository.findByIdForUpdate(assessmentId))
                .thenReturn(Optional.of(assessment));

        ProviderSkillAssessment result =
                service.startAssessment(
                        adminJwt,
                        assessmentId
                );

        assertEquals(
                SkillAssessmentStatus.IN_PROGRESS,
                result.getStatus()
        );

        assertNotNull(result.getStartedAt());

        DomainEvent event = capturePublishedEvent();

        assertEquals(
                "SKILL_ASSESSMENT_STARTED",
                event.eventType()
        );
    }

    // ---------------------------------------------------------
    // ADMIN ASSESSMENT COMPLETION
    // ---------------------------------------------------------

    @Test
    void shouldVerifyAssessmentAndPublishCompletedEvent() {
        ProviderSkillAssessment assessment =
                inProgressAssessment();

        when(assessmentRepository.findByIdForUpdate(assessmentId))
                .thenReturn(Optional.of(assessment));

        ProviderSkillAssessment result =
                service.verifyAssessment(
                        adminJwt,
                        assessmentId,
                        "Provider demonstrated the required skills.",
                        List.of()
                );

        assertEquals(
                SkillAssessmentStatus.VERIFIED,
                result.getStatus()
        );

        assertEquals(
                SkillAssessmentOutcome.PASS,
                result.getOutcome()
        );

        assertNotNull(result.getCompletedAt());

        DomainEvent event = capturePublishedEvent();

        assertEquals(
                "SKILL_ASSESSMENT_COMPLETED",
                event.eventType()
        );
    }

    @Test
    void shouldRejectAssessmentAndPublishCompletedEvent() {
        ProviderSkillAssessment assessment =
                inProgressAssessment();

        when(assessmentRepository.findByIdForUpdate(assessmentId))
                .thenReturn(Optional.of(assessment));

        ProviderSkillAssessment result =
                service.rejectAssessment(
                        adminJwt,
                        assessmentId,
                        "Required practical standard was not met.",
                        List.of()
                );

        assertEquals(
                SkillAssessmentStatus.REJECTED,
                result.getStatus()
        );

        assertEquals(
                SkillAssessmentOutcome.FAIL,
                result.getOutcome()
        );

        DomainEvent event = capturePublishedEvent();

        assertEquals(
                "SKILL_ASSESSMENT_COMPLETED",
                event.eventType()
        );
    }

    @Test
    void shouldRequireReassessmentAndPublishCompletedEvent() {
        ProviderSkillAssessment assessment =
                inProgressAssessment();

        LocalDate dueDate = LocalDate.now().plusDays(30);

        when(assessmentRepository.findByIdForUpdate(assessmentId))
                .thenReturn(Optional.of(assessment));

        ProviderSkillAssessment result =
                service.requireReassessment(
                        adminJwt,
                        assessmentId,
                        "Further practical assessment is required.",
                        List.of(),
                        dueDate
                );

        assertEquals(
                SkillAssessmentStatus.REASSESSMENT_REQUIRED,
                result.getStatus()
        );

        assertEquals(
                SkillAssessmentOutcome.NEEDS_REASSESSMENT,
                result.getOutcome()
        );

        assertEquals(
                dueDate,
                result.getReassessmentDueDate()
        );

        DomainEvent event = capturePublishedEvent();

        assertEquals(
                "SKILL_ASSESSMENT_COMPLETED",
                event.eventType()
        );
    }

    // ---------------------------------------------------------
    // PROVIDER REASSESSMENT
    // ---------------------------------------------------------

    @Test
    void shouldCreateReassessmentLinkedToPreviousAttempt() {
        ProviderSkillAssessment previous =
                inProgressAssessment();

        previous.requireReassessment(
                "Further practical assessment is required.",
                List.of(),
                LocalDate.now().plusDays(30)
        );

        when(profileRepository.findByAuthUserId(
                "provider-auth-user"
        )).thenReturn(Optional.of(profile));

        when(assessmentRepository.findByIdAndProviderIdForUpdate(
                assessmentId,
                providerId
        )).thenReturn(Optional.of(previous));

        when(assessmentRepository.existsByPreviousAssessment_Id(
                assessmentId
        )).thenReturn(false);

        mockProviderSkillLookup();

        ProviderSkillAssessment result =
                service.createReassessment(
                        providerJwt,
                        assessmentId,
                        List.of(providerSkillId)
                );

        assertNotNull(result.getId());

        assertEquals(
                SkillAssessmentStatus.PENDING_SCHEDULING,
                result.getStatus()
        );

        assertEquals(
                assessmentId,
                result.getPreviousAssessment().getId()
        );

        assertEquals(
                List.of(providerSkillId),
                result.getProviderSkills()
                        .stream()
                        .map(ProviderSkill::getId)
                        .toList()
        );

        verify(assessmentRepository)
                .findByIdAndProviderIdForUpdate(
                        assessmentId,
                        providerId
                );

        DomainEvent event = capturePublishedEvent();

        assertEquals(
                "SKILL_ASSESSMENT_REQUESTED",
                event.eventType()
        );

        assertEquals(
                result.getId(),
                event.aggregateId()
        );
    }

    @Test
    void shouldRejectDuplicateReassessmentAttempt() {
        ProviderSkillAssessment previous =
                inProgressAssessment();

        previous.requireReassessment(
                "Further practical assessment is required.",
                List.of(),
                LocalDate.now().plusDays(30)
        );

        when(profileRepository.findByAuthUserId(
                "provider-auth-user"
        )).thenReturn(Optional.of(profile));

        when(assessmentRepository.findByIdAndProviderIdForUpdate(
                assessmentId,
                providerId
        )).thenReturn(Optional.of(previous));

        when(assessmentRepository.existsByPreviousAssessment_Id(
                assessmentId
        )).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createReassessment(
                        providerJwt,
                        assessmentId,
                        List.of(providerSkillId)
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        verify(assessmentRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(outboxEventPublisher);
    }

    @Test
    void shouldPreserveVerifiedSkillWhenReassessmentIsRequired() {
        providerSkill.updateVerificationStatus(
                ProviderSkillStatus.VERIFIED
        );

        ProviderSkillAssessment assessment =
                inProgressAssessment();

        when(assessmentRepository.findByIdForUpdate(assessmentId))
                .thenReturn(Optional.of(assessment));

        ProviderSkillAssessment result =
                service.requireReassessment(
                        adminJwt,
                        assessmentId,
                        "Further practical assessment is required.",
                        List.of(),
                        LocalDate.now().plusDays(30)
                );

        assertEquals(
                SkillAssessmentStatus.REASSESSMENT_REQUIRED,
                result.getStatus()
        );

        assertEquals(
                ProviderSkillStatus.VERIFIED,
                providerSkill.getStatus(),
                "Existing verification must remain active during reassessment"
        );

        verify(providerSkillRepository, never())
                .saveAllAndFlush(anyList());

        ArgumentCaptor<DomainEvent> captor =
                ArgumentCaptor.forClass(DomainEvent.class);

        verify(outboxEventPublisher).publish(captor.capture());

        assertEquals(
                "SKILL_ASSESSMENT_COMPLETED",
                captor.getValue().eventType()
        );
    }

    @Test
    void shouldRevokePreviouslyVerifiedSkillWhenReassessmentFails() {
        providerSkill.updateVerificationStatus(
                ProviderSkillStatus.VERIFIED
        );

        ProviderSkillAssessment previous =
                inProgressAssessment();

        previous.requireReassessment(
                "Further practical assessment is required.",
                List.of(),
                LocalDate.now().plusDays(30)
        );

        ReflectionTestUtils.setField(
                previous,
                "id",
                UUID.randomUUID()
        );

        ProviderSkillAssessment reassessment =
                ProviderSkillAssessment.forProviderSkills(
                        profile,
                        SkillAssessmentType.PRACTICAL,
                        List.of(providerSkill),
                        previous
                );

        ReflectionTestUtils.setField(
                reassessment,
                "id",
                assessmentId
        );

        reassessment.schedule(
                "admin-auth-user",
                Instant.now().plusSeconds(3600)
        );

        reassessment.start();

        when(assessmentRepository.findByIdForUpdate(assessmentId))
                .thenReturn(Optional.of(reassessment));

        service.rejectAssessment(
                adminJwt,
                assessmentId,
                "Required practical standard was not met.",
                List.of()
        );

        assertEquals(
                ProviderSkillStatus.REVOKED,
                providerSkill.getStatus()
        );

        verify(providerSkillRepository).saveAllAndFlush(
                List.of(providerSkill)
        );
    }

    @Test
    void shouldKeepSkillVerifiedWhenReassessmentSucceeds() {
        providerSkill.updateVerificationStatus(
                ProviderSkillStatus.VERIFIED
        );

        ProviderSkillAssessment previous =
                inProgressAssessment();

        previous.requireReassessment(
                "Further practical assessment is required.",
                List.of(),
                LocalDate.now().plusDays(30)
        );

        ReflectionTestUtils.setField(
                previous,
                "id",
                UUID.randomUUID()
        );

        ProviderSkillAssessment reassessment =
                ProviderSkillAssessment.forProviderSkills(
                        profile,
                        SkillAssessmentType.PRACTICAL,
                        List.of(providerSkill),
                        previous
                );

        ReflectionTestUtils.setField(
                reassessment,
                "id",
                assessmentId
        );

        reassessment.schedule(
                "admin-auth-user",
                Instant.now().plusSeconds(3600)
        );

        reassessment.start();

        when(assessmentRepository.findByIdForUpdate(assessmentId))
                .thenReturn(Optional.of(reassessment));

        service.verifyAssessment(
                adminJwt,
                assessmentId,
                "Provider successfully passed reassessment.",
                List.of()
        );

        assertEquals(
                ProviderSkillStatus.VERIFIED,
                providerSkill.getStatus()
        );

        verify(providerSkillRepository).saveAllAndFlush(
                List.of(providerSkill)
        );
    }

}
