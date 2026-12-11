
package com.pm.providerservice.application.mapper;

import com.pm.contracts.provider.ProviderCertificationCreatedEvent;
import com.pm.contracts.provider.ProviderCertificationDeletedEvent;
import com.pm.contracts.provider.ProviderCertificationUpdatedEvent;
import com.pm.contracts.provider.ProviderQualificationCreatedEvent;
import com.pm.contracts.provider.ProviderQualificationDeletedEvent;
import com.pm.contracts.provider.ProviderQualificationUpdatedEvent;
import com.pm.providerservice.domain.CredentialVerificationStatus;
import com.pm.providerservice.domain.ProviderCertification;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderQualification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ProviderCredentialEventMapperTest {

    private ProviderCredentialEventMapper mapper;

    private UUID providerId;
    private UUID qualificationId;
    private UUID certificationId;
    private UUID evidenceMediaId;

    private ProviderProfile profile;

    @BeforeEach
    void setUp() {
        mapper = new ProviderCredentialEventMapper();

        providerId = UUID.randomUUID();
        qualificationId = UUID.randomUUID();
        certificationId = UUID.randomUUID();
        evidenceMediaId = UUID.randomUUID();

        profile = new ProviderProfile(
                UUID.randomUUID().toString(),
                "Emmanuel Services",
                "Engineering",
                "provider@example.com"
        );

        ReflectionTestUtils.setField(
                profile,
                "id",
                providerId
        );
    }

    // =========================================================
    // QUALIFICATION EVENT MAPPING
    // =========================================================

    @Test
    void shouldMapQualificationCreatedEvent() {
        ProviderQualification qualification =
                new ProviderQualification(
                        profile,
                        "B.Sc. Computer Engineering",
                        "University of Abuja",
                        "Computer Engineering",
                        LocalDate.of(2020, 6, 15),
                        evidenceMediaId
                );

        ReflectionTestUtils.setField(
                qualification,
                "id",
                qualificationId
        );

        ProviderQualificationCreatedEvent event =
                mapper.toCreatedEvent(qualification);

        assertAll(
                () -> assertNotNull(event.eventId()),
                () -> assertEquals(1, event.eventVersion()),
                () -> assertNotNull(event.occurredAt()),

                () -> assertEquals(
                        qualificationId,
                        event.qualificationId()
                ),

                () -> assertEquals(
                        providerId,
                        event.providerId()
                ),

                () -> assertEquals(
                        "B.Sc. Computer Engineering",
                        event.title()
                ),

                () -> assertEquals(
                        "University of Abuja",
                        event.institution()
                ),

                () -> assertEquals(
                        "Computer Engineering",
                        event.fieldOfStudy()
                ),

                () -> assertEquals(
                        LocalDate.of(2020, 6, 15),
                        event.dateAwarded()
                ),

                () -> assertEquals(
                        evidenceMediaId,
                        event.evidenceMediaId()
                ),

                () -> assertEquals(
                        CredentialVerificationStatus.PENDING.name(),
                        event.verificationStatus()
                )
        );
    }

    @Test
    void shouldMapQualificationUpdatedEventWithCurrentVerificationStatus() {
        ProviderQualification qualification =
                new ProviderQualification(
                        profile,
                        "M.Sc. Computer Engineering",
                        "University of Lagos",
                        "Software Engineering",
                        LocalDate.of(2023, 6, 15),
                        evidenceMediaId
                );

        ReflectionTestUtils.setField(
                qualification,
                "id",
                qualificationId
        );

        ProviderQualificationUpdatedEvent event =
                mapper.toUpdatedEvent(qualification);

        assertAll(
                () -> assertNotNull(event.eventId()),
                () -> assertEquals(1, event.eventVersion()),
                () -> assertNotNull(event.occurredAt()),

                () -> assertEquals(
                        qualificationId,
                        event.qualificationId()
                ),

                () -> assertEquals(
                        providerId,
                        event.providerId()
                ),

                () -> assertEquals(
                        "M.Sc. Computer Engineering",
                        event.title()
                ),

                () -> assertEquals(
                        "University of Lagos",
                        event.institution()
                ),

                () -> assertEquals(
                        "Software Engineering",
                        event.fieldOfStudy()
                ),

                () -> assertEquals(
                        LocalDate.of(2023, 6, 15),
                        event.dateAwarded()
                ),

                () -> assertEquals(
                        evidenceMediaId,
                        event.evidenceMediaId()
                ),

                () -> assertEquals(
                        CredentialVerificationStatus.PENDING.name(),
                        event.verificationStatus()
                )
        );
    }

    @Test
    void shouldMapQualificationDeletedEvent() {
        ProviderQualification qualification =
                new ProviderQualification(
                        profile,
                        "B.Sc. Computer Engineering",
                        "University of Abuja",
                        "Computer Engineering",
                        LocalDate.of(2020, 6, 15),
                        evidenceMediaId
                );

        ReflectionTestUtils.setField(
                qualification,
                "id",
                qualificationId
        );

        ProviderQualificationDeletedEvent event =
                mapper.toDeletedEvent(qualification);

        assertAll(
                () -> assertNotNull(event.eventId()),
                () -> assertEquals(1, event.eventVersion()),
                () -> assertNotNull(event.occurredAt()),

                () -> assertEquals(
                        qualificationId,
                        event.qualificationId()
                ),

                () -> assertEquals(
                        providerId,
                        event.providerId()
                )
        );
    }

    // =========================================================
    // CERTIFICATION EVENT MAPPING
    // =========================================================

    @Test
    void shouldMapCertificationCreatedEvent() {
        ProviderCertification certification =
                new ProviderCertification(
                        profile,
                        "AWS Solutions Architect",
                        "Amazon Web Services",
                        "AWS-12345",
                        LocalDate.of(2023, 5, 10),
                        LocalDate.of(2027, 5, 10),
                        evidenceMediaId
                );

        ReflectionTestUtils.setField(
                certification,
                "id",
                certificationId
        );

        ProviderCertificationCreatedEvent event =
                mapper.toCreatedEvent(certification);

        assertAll(
                () -> assertNotNull(event.eventId()),
                () -> assertEquals(1, event.eventVersion()),
                () -> assertNotNull(event.occurredAt()),

                () -> assertEquals(
                        certificationId,
                        event.certificationId()
                ),

                () -> assertEquals(
                        providerId,
                        event.providerId()
                ),

                () -> assertEquals(
                        "AWS Solutions Architect",
                        event.name()
                ),

                () -> assertEquals(
                        "Amazon Web Services",
                        event.issuingOrganization()
                ),

                () -> assertEquals(
                        "AWS-12345",
                        event.certificateNumber()
                ),

                () -> assertEquals(
                        LocalDate.of(2023, 5, 10),
                        event.dateIssued()
                ),

                () -> assertEquals(
                        LocalDate.of(2027, 5, 10),
                        event.expiryDate()
                ),

                () -> assertEquals(
                        evidenceMediaId,
                        event.evidenceMediaId()
                ),

                () -> assertEquals(
                        CredentialVerificationStatus.PENDING.name(),
                        event.verificationStatus()
                )
        );
    }

    @Test
    void shouldMapCertificationUpdatedEventWithCurrentVerificationStatus() {
        ProviderCertification certification =
                new ProviderCertification(
                        profile,
                        "AWS Advanced Solutions Architect",
                        "Amazon Web Services",
                        "AWS-67890",
                        LocalDate.of(2024, 5, 10),
                        LocalDate.of(2028, 5, 10),
                        evidenceMediaId
                );

        ReflectionTestUtils.setField(
                certification,
                "id",
                certificationId
        );

        ProviderCertificationUpdatedEvent event =
                mapper.toUpdatedEvent(certification);

        assertAll(
                () -> assertNotNull(event.eventId()),
                () -> assertEquals(1, event.eventVersion()),
                () -> assertNotNull(event.occurredAt()),

                () -> assertEquals(
                        certificationId,
                        event.certificationId()
                ),

                () -> assertEquals(
                        providerId,
                        event.providerId()
                ),

                () -> assertEquals(
                        "AWS Advanced Solutions Architect",
                        event.name()
                ),

                () -> assertEquals(
                        "Amazon Web Services",
                        event.issuingOrganization()
                ),

                () -> assertEquals(
                        "AWS-67890",
                        event.certificateNumber()
                ),

                () -> assertEquals(
                        LocalDate.of(2024, 5, 10),
                        event.dateIssued()
                ),

                () -> assertEquals(
                        LocalDate.of(2028, 5, 10),
                        event.expiryDate()
                ),

                () -> assertEquals(
                        evidenceMediaId,
                        event.evidenceMediaId()
                ),

                () -> assertEquals(
                        CredentialVerificationStatus.PENDING.name(),
                        event.verificationStatus()
                )
        );
    }

    @Test
    void shouldMapCertificationDeletedEvent() {
        ProviderCertification certification =
                new ProviderCertification(
                        profile,
                        "AWS Solutions Architect",
                        "Amazon Web Services",
                        "AWS-12345",
                        LocalDate.of(2023, 5, 10),
                        LocalDate.of(2027, 5, 10),
                        evidenceMediaId
                );

        ReflectionTestUtils.setField(
                certification,
                "id",
                certificationId
        );

        ProviderCertificationDeletedEvent event =
                mapper.toDeletedEvent(certification);

        assertAll(
                () -> assertNotNull(event.eventId()),
                () -> assertEquals(1, event.eventVersion()),
                () -> assertNotNull(event.occurredAt()),

                () -> assertEquals(
                        certificationId,
                        event.certificationId()
                ),

                () -> assertEquals(
                        providerId,
                        event.providerId()
                )
        );
    }

    // =========================================================
    // EVENT METADATA
    // =========================================================

    @Test
    void shouldGenerateUniqueEventIdsForSeparateMappingOperations() {
        ProviderQualification qualification =
                new ProviderQualification(
                        profile,
                        "B.Sc. Computer Engineering",
                        "University of Abuja",
                        "Computer Engineering",
                        LocalDate.of(2020, 6, 15),
                        evidenceMediaId
                );

        ReflectionTestUtils.setField(
                qualification,
                "id",
                qualificationId
        );

        ProviderQualificationCreatedEvent firstEvent =
                mapper.toCreatedEvent(qualification);

        ProviderQualificationCreatedEvent secondEvent =
                mapper.toCreatedEvent(qualification);

        assertNotEquals(
                firstEvent.eventId(),
                secondEvent.eventId()
        );
    }

    @Test
    void shouldGenerateOccurrenceTimeForMappedEvents() {
        ProviderCertification certification =
                new ProviderCertification(
                        profile,
                        "AWS Solutions Architect",
                        "Amazon Web Services",
                        "AWS-12345",
                        LocalDate.of(2023, 5, 10),
                        LocalDate.of(2027, 5, 10),
                        evidenceMediaId
                );

        ReflectionTestUtils.setField(
                certification,
                "id",
                certificationId
        );

        Instant beforeMapping = Instant.now();

        ProviderCertificationCreatedEvent event =
                mapper.toCreatedEvent(certification);

        Instant afterMapping = Instant.now();

        assertNotNull(event.occurredAt());

        assertFalse(event.occurredAt().isBefore(beforeMapping));
        assertFalse(event.occurredAt().isAfter(afterMapping));
    }
}
