package com.pm.providerservice.application.service;

import com.pm.providerservice.api.dto.request.CreateCertificationRequest;
import com.pm.providerservice.api.dto.request.CreateQualificationRequest;
import com.pm.providerservice.api.dto.request.UpdateCertificationRequest;
import com.pm.providerservice.api.dto.request.UpdateQualificationRequest;
import com.pm.providerservice.api.dto.response.OwnerCertificationResponse;
import com.pm.providerservice.api.dto.response.OwnerQualificationResponse;
import com.pm.providerservice.api.dto.response.PublicCertificationResponse;
import com.pm.providerservice.api.dto.response.PublicQualificationResponse;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.UUID;

public interface ProviderCredentialService {

    OwnerQualificationResponse createQualification(
            Jwt jwt,
            CreateQualificationRequest request
    );

    List<OwnerQualificationResponse> getMyQualifications(Jwt jwt);

    OwnerQualificationResponse updateQualification(
            Jwt jwt,
            UUID qualificationId,
            UpdateQualificationRequest request
    );

    void deleteQualification(Jwt jwt, UUID qualificationId);

    List<PublicQualificationResponse> getPublicQualifications(
            UUID providerId
    );

    OwnerCertificationResponse createCertification(
            Jwt jwt,
            CreateCertificationRequest request
    );

    List<OwnerCertificationResponse> getMyCertifications(Jwt jwt);

    OwnerCertificationResponse updateCertification(
            Jwt jwt,
            UUID certificationId,
            UpdateCertificationRequest request
    );

    void deleteCertification(Jwt jwt, UUID certificationId);

    List<PublicCertificationResponse> getPublicCertifications(
            UUID providerId
    );
}