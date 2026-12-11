package com.pm.providerservice.repository;

import com.pm.providerservice.domain.ProviderSkillAssessment;
import com.pm.providerservice.domain.SkillAssessmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProviderSkillAssessmentRepository
        extends JpaRepository<ProviderSkillAssessment, UUID> {

    List<ProviderSkillAssessment>
    findAllByProviderProfile_IdOrderByCreatedAtDesc(UUID providerId);

    Optional<ProviderSkillAssessment>
    findByIdAndProviderProfile_Id(
            UUID assessmentId,
            UUID providerId
    );

    List<ProviderSkillAssessment>
    findAllByAssessorUserIdOrderByScheduledAtAsc(String assessorUserId);

    List<ProviderSkillAssessment>
    findAllByStatusOrderByCreatedAtAsc(
            SkillAssessmentStatus status
    );

    boolean existsByPreviousAssessment_Id(UUID previousAssessmentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT assessment
            FROM ProviderSkillAssessment assessment
            WHERE assessment.id = :assessmentId
            AND assessment.providerProfile.id = :providerId
            """)
    Optional<ProviderSkillAssessment> findByIdAndProviderIdForUpdate(
            @Param("assessmentId") UUID assessmentId,
            @Param("providerId") UUID providerId
    );

    @Query("""
            SELECT assessment
            FROM ProviderSkillAssessment assessment
            WHERE assessment.providerProfile.id = :providerId
            AND assessment.status = :status
            ORDER BY assessment.createdAt DESC
            """)
    List<ProviderSkillAssessment> findByProviderIdAndStatus(
            @Param("providerId") UUID providerId,
            @Param("status") SkillAssessmentStatus status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT assessment
        FROM ProviderSkillAssessment assessment
        WHERE assessment.id = :assessmentId
        """)
    Optional<ProviderSkillAssessment> findByIdForUpdate(
            @Param("assessmentId") UUID assessmentId
    );

    List<ProviderSkillAssessment>
    findAllByProviderProfile_IdInAndStatusOrderByCompletedAtDesc(
            List<UUID> providerIds,
            SkillAssessmentStatus status
    );
}