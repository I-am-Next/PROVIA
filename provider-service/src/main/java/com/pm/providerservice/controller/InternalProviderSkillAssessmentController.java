package com.pm.providerservice.controller;

import com.pm.providerservice.api.dto.request.CompleteSkillAssessmentRequest;
import com.pm.providerservice.api.dto.request.ScheduleSkillAssessmentRequest;
import com.pm.providerservice.api.dto.response.AdminSkillAssessmentResponse;
import com.pm.providerservice.application.mapper.ProviderSkillAssessmentMapper;
import com.pm.providerservice.application.service.ProviderSkillAssessmentAdminQueryService;
import com.pm.providerservice.application.service.ProviderSkillAssessmentService;
import com.pm.providerservice.domain.SkillAssessmentStatus;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/internal/admin/skill-assessments")
public class InternalProviderSkillAssessmentController {

    private final ProviderSkillAssessmentService assessmentService;
    private final ProviderSkillAssessmentAdminQueryService adminQueryService;
    private final ProviderSkillAssessmentMapper mapper;

    public InternalProviderSkillAssessmentController(
            ProviderSkillAssessmentService assessmentService,
            ProviderSkillAssessmentAdminQueryService adminQueryService,
            ProviderSkillAssessmentMapper mapper
    ) {
        this.assessmentService = assessmentService;
        this.adminQueryService = adminQueryService;
        this.mapper = mapper;
    }

    // ---------------------------------------------------------
    // ADMIN QUERY OPERATIONS
    // ---------------------------------------------------------

    @GetMapping
    public ResponseEntity<List<AdminSkillAssessmentResponse>> getAssessments(
            @RequestParam(required = false) SkillAssessmentStatus status
    ) {
        return ResponseEntity.ok(
                mapper.toAdminResponses(
                        adminQueryService.getAssessments(status)
                )
        );
    }

    @GetMapping("/{assessmentId}")
    public ResponseEntity<AdminSkillAssessmentResponse> getAssessment(
            @PathVariable UUID assessmentId
    ) {
        return ResponseEntity.ok(
                mapper.toAdminResponse(
                        adminQueryService.getAssessment(assessmentId)
                )
        );
    }

    // ---------------------------------------------------------
    // ADMIN ASSESSMENT ACTIONS
    // ---------------------------------------------------------

    @PostMapping("/{assessmentId}/schedule")
    public ResponseEntity<AdminSkillAssessmentResponse> scheduleAssessment(
            @PathVariable UUID assessmentId,
            @RequestHeader("X-Admin-Account-Id") UUID adminAccountId,
            @RequestHeader("X-Admin-Auth-User-Id") UUID adminAuthUserId,
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody ScheduleSkillAssessmentRequest request
    ) {
        validateAdminIdentifiers(adminAccountId, adminAuthUserId);

        return ResponseEntity.ok(
                mapper.toAdminResponse(
                        assessmentService.scheduleAssessment(
                                buildAdminJwt(adminAuthUserId, authorization),
                                assessmentId,
                                request.scheduledAt()
                        )
                )
        );
    }

    @PostMapping("/{assessmentId}/start")
    public ResponseEntity<AdminSkillAssessmentResponse> startAssessment(
            @PathVariable UUID assessmentId,
            @RequestHeader("X-Admin-Account-Id") UUID adminAccountId,
            @RequestHeader("X-Admin-Auth-User-Id") UUID adminAuthUserId,
            @RequestHeader("Authorization") String authorization
    ) {
        validateAdminIdentifiers(adminAccountId, adminAuthUserId);

        return ResponseEntity.ok(
                mapper.toAdminResponse(
                        assessmentService.startAssessment(
                                buildAdminJwt(adminAuthUserId, authorization),
                                assessmentId
                        )
                )
        );
    }

    @PostMapping("/{assessmentId}/verify")
    public ResponseEntity<AdminSkillAssessmentResponse> verifyAssessment(
            @PathVariable UUID assessmentId,
            @RequestHeader("X-Admin-Account-Id") UUID adminAccountId,
            @RequestHeader("X-Admin-Auth-User-Id") UUID adminAuthUserId,
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody CompleteSkillAssessmentRequest request
    ) {
        validateAdminIdentifiers(adminAccountId, adminAuthUserId);

        return ResponseEntity.ok(
                mapper.toAdminResponse(
                        assessmentService.verifyAssessment(
                                buildAdminJwt(adminAuthUserId, authorization),
                                assessmentId,
                                request.assessmentNotes(),
                                request.evidenceMediaIds()
                        )
                )
        );
    }

    @PostMapping("/{assessmentId}/reject")
    public ResponseEntity<AdminSkillAssessmentResponse> rejectAssessment(
            @PathVariable UUID assessmentId,
            @RequestHeader("X-Admin-Account-Id") UUID adminAccountId,
            @RequestHeader("X-Admin-Auth-User-Id") UUID adminAuthUserId,
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody CompleteSkillAssessmentRequest request
    ) {
        validateAdminIdentifiers(adminAccountId, adminAuthUserId);

        return ResponseEntity.ok(
                mapper.toAdminResponse(
                        assessmentService.rejectAssessment(
                                buildAdminJwt(adminAuthUserId, authorization),
                                assessmentId,
                                request.assessmentNotes(),
                                request.evidenceMediaIds()
                        )
                )
        );
    }

    @PostMapping("/{assessmentId}/require-reassessment")
    public ResponseEntity<AdminSkillAssessmentResponse> requireReassessment(
            @PathVariable UUID assessmentId,
            @RequestHeader("X-Admin-Account-Id") UUID adminAccountId,
            @RequestHeader("X-Admin-Auth-User-Id") UUID adminAuthUserId,
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody CompleteSkillAssessmentRequest request
    ) {
        validateAdminIdentifiers(adminAccountId, adminAuthUserId);

        return ResponseEntity.ok(
                mapper.toAdminResponse(
                        assessmentService.requireReassessment(
                                buildAdminJwt(adminAuthUserId, authorization),
                                assessmentId,
                                request.assessmentNotes(),
                                request.evidenceMediaIds(),
                                request.reassessmentDueDate()
                        )
                )
        );
    }

    // ---------------------------------------------------------
    // ADMIN CONTEXT
    // ---------------------------------------------------------

    private void validateAdminIdentifiers(
            UUID adminAccountId,
            UUID adminAuthUserId
    ) {
        if (adminAccountId == null) {
            throw new IllegalArgumentException(
                    "Admin account ID is required."
            );
        }

        if (adminAuthUserId == null) {
            throw new IllegalArgumentException(
                    "Admin auth user ID is required."
            );
        }
    }

    private Jwt buildAdminJwt(
            UUID adminAuthUserId,
            String authorization
    ) {
        if (adminAuthUserId == null) {
            throw new IllegalArgumentException(
                    "Admin auth user ID is required."
            );
        }

        if (authorization == null
                || !authorization.startsWith("Bearer ")) {
            throw new IllegalArgumentException(
                    "A valid Bearer authorization header is required."
            );
        }

        String token = authorization.substring(7).trim();

        if (token.isBlank()) {
            throw new IllegalArgumentException(
                    "Bearer token is required."
            );
        }

        return Jwt.withTokenValue(token)
                .header("alg", "none")
                .subject(adminAuthUserId.toString())
                .build();
    }
}