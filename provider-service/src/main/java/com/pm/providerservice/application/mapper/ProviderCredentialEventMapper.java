package com.pm.providerservice.application.mapper;

import com.pm.contracts.provider.ProviderCertificationCreatedEvent;
import com.pm.contracts.provider.ProviderCertificationDeletedEvent;
import com.pm.contracts.provider.ProviderCertificationUpdatedEvent;
import com.pm.contracts.provider.ProviderQualificationCreatedEvent;
import com.pm.contracts.provider.ProviderQualificationDeletedEvent;
import com.pm.contracts.provider.ProviderQualificationUpdatedEvent;
import com.pm.providerservice.domain.ProviderCertification;
import com.pm.providerservice.domain.ProviderQualification;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class ProviderCredentialEventMapper {

    public ProviderQualificationCreatedEvent toCreatedEvent(
            ProviderQualification qualification
    ) {
        return new ProviderQualificationCreatedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                qualification.getId(),
                qualification.getProviderProfile().getId(),
                qualification.getTitle(),
                qualification.getInstitution(),
                qualification.getFieldOfStudy(),
                qualification.getDateAwarded(),
                qualification.getEvidenceMediaId(),
                qualification.getVerificationStatus().name()
        );
    }

    public ProviderQualificationUpdatedEvent toUpdatedEvent(
            ProviderQualification qualification
    ) {
        return new ProviderQualificationUpdatedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                qualification.getId(),
                qualification.getProviderProfile().getId(),
                qualification.getTitle(),
                qualification.getInstitution(),
                qualification.getFieldOfStudy(),
                qualification.getDateAwarded(),
                qualification.getEvidenceMediaId(),
                qualification.getVerificationStatus().name()
        );
    }

    public ProviderQualificationDeletedEvent toDeletedEvent(
            ProviderQualification qualification
    ) {
        return new ProviderQualificationDeletedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                qualification.getId(),
                qualification.getProviderProfile().getId()
        );
    }

    public ProviderCertificationCreatedEvent toCreatedEvent(
            ProviderCertification certification
    ) {
        return new ProviderCertificationCreatedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                certification.getId(),
                certification.getProviderProfile().getId(),
                certification.getName(),
                certification.getIssuingOrganization(),
                certification.getCertificateNumber(),
                certification.getDateIssued(),
                certification.getExpiryDate(),
                certification.getEvidenceMediaId(),
                certification.getVerificationStatus().name()
        );
    }

    public ProviderCertificationUpdatedEvent toUpdatedEvent(
            ProviderCertification certification
    ) {
        return new ProviderCertificationUpdatedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                certification.getId(),
                certification.getProviderProfile().getId(),
                certification.getName(),
                certification.getIssuingOrganization(),
                certification.getCertificateNumber(),
                certification.getDateIssued(),
                certification.getExpiryDate(),
                certification.getEvidenceMediaId(),
                certification.getVerificationStatus().name()
        );
    }

    public ProviderCertificationDeletedEvent toDeletedEvent(
            ProviderCertification certification
    ) {
        return new ProviderCertificationDeletedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                certification.getId(),
                certification.getProviderProfile().getId()
        );
    }
}