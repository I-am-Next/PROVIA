package com.pm.providerservice.application.mapper;

import com.pm.providerservice.api.dto.response.OwnerCertificationResponse;
import com.pm.providerservice.api.dto.response.OwnerQualificationResponse;
import com.pm.providerservice.api.dto.response.PublicCertificationResponse;
import com.pm.providerservice.api.dto.response.PublicQualificationResponse;
import com.pm.providerservice.domain.ProviderCertification;
import com.pm.providerservice.domain.ProviderQualification;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class ProviderCredentialMapper {

    public OwnerQualificationResponse toOwnerResponse(
            ProviderQualification qualification
    ) {
        return new OwnerQualificationResponse(
                qualification.getId(),
                qualification.getTitle(),
                qualification.getInstitution(),
                qualification.getFieldOfStudy(),
                qualification.getDateAwarded(),
                qualification.getEvidenceMediaId(),
                qualification.getVerificationStatus(),
                qualification.getCreatedAt(),
                qualification.getUpdatedAt()
        );
    }

    public PublicQualificationResponse toPublicResponse(
            ProviderQualification qualification
    ) {
        return new PublicQualificationResponse(
                qualification.getId(),
                qualification.getTitle(),
                qualification.getInstitution(),
                qualification.getFieldOfStudy(),
                qualification.getDateAwarded()
        );
    }

    public OwnerCertificationResponse toOwnerResponse(
            ProviderCertification certification
    ) {
        return new OwnerCertificationResponse(
                certification.getId(),
                certification.getName(),
                certification.getIssuingOrganization(),
                certification.getCertificateNumber(),
                certification.getDateIssued(),
                certification.getExpiryDate(),
                certification.getEvidenceMediaId(),
                certification.getVerificationStatus(),
                certification.getCreatedAt(),
                certification.getUpdatedAt()
        );
    }

    public PublicCertificationResponse toPublicResponse(
            ProviderCertification certification
    ) {
        LocalDate today = LocalDate.now();

        return new PublicCertificationResponse(
                certification.getId(),
                certification.getName(),
                certification.getIssuingOrganization(),
                certification.getDateIssued(),
                certification.getExpiryDate(),
                certification.isExpired(today)
        );
    }
}