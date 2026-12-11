package com.pm.providerservice.controller;

import com.pm.providerservice.api.dto.request.CompleteSkillAssessmentRequest;
import com.pm.providerservice.api.dto.request.CreateReassessmentRequest;
import com.pm.providerservice.api.dto.request.CreateSkillAssessmentRequest;
import com.pm.providerservice.api.dto.request.ScheduleSkillAssessmentRequest;
import com.pm.providerservice.api.dto.response.AdminSkillAssessmentResponse;
import com.pm.providerservice.api.dto.response.OwnerSkillAssessmentResponse;
import com.pm.providerservice.application.mapper.ProviderSkillAssessmentMapper;
import com.pm.providerservice.application.service.ProviderSkillAssessmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/providers/profile/skill-assessments")
public class ProviderSkillAssessmentController {

    private final ProviderSkillAssessmentService assessmentService;
    private final ProviderSkillAssessmentMapper mapper;

    public ProviderSkillAssessmentController(
            ProviderSkillAssessmentService assessmentService,
            ProviderSkillAssessmentMapper mapper
    ) {
        this.assessmentService = assessmentService;
        this.mapper = mapper;
    }

    // Provider operations

    @PostMapping
    public ResponseEntity<OwnerSkillAssessmentResponse> requestAssessment(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateSkillAssessmentRequest request
    ) {
        var assessment = assessmentService.requestAssessment(
                jwt,
                request.assessmentType(),
                request.providerSkillIds()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mapper.toOwnerResponse(assessment));
    }

    @GetMapping
    public ResponseEntity<List<OwnerSkillAssessmentResponse>> getMyAssessments(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(
                mapper.toOwnerResponses(
                        assessmentService.getMyAssessments(jwt)
                )
        );
    }

    @GetMapping("/{assessmentId}")
    public ResponseEntity<OwnerSkillAssessmentResponse> getMyAssessment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID assessmentId
    ) {
        return ResponseEntity.ok(
                mapper.toOwnerResponse(
                        assessmentService.getMyAssessment(jwt, assessmentId)
                )
        );
    }

    @PostMapping("/{assessmentId}/reassessments")
    public ResponseEntity<OwnerSkillAssessmentResponse> createReassessment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID assessmentId,
            @Valid @RequestBody CreateReassessmentRequest request
    ) {
        var assessment = assessmentService.createReassessment(
                jwt,
                assessmentId,
                request.providerSkillIds()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mapper.toOwnerResponse(assessment));
    }

    // ADMIN operations

    @PostMapping("/{assessmentId}/schedule")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminSkillAssessmentResponse> scheduleAssessment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID assessmentId,
            @Valid @RequestBody ScheduleSkillAssessmentRequest request
    ) {
        var assessment = assessmentService.scheduleAssessment(
                jwt,
                assessmentId,
                request.scheduledAt()
        );

        return ResponseEntity.ok(
                mapper.toAdminResponse(assessment)
        );
    }

    @PostMapping("/{assessmentId}/start")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminSkillAssessmentResponse> startAssessment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID assessmentId
    ) {
        var assessment = assessmentService.startAssessment(
                jwt,
                assessmentId
        );

        return ResponseEntity.ok(
                mapper.toAdminResponse(assessment)
        );
    }

    @PostMapping("/{assessmentId}/verify")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminSkillAssessmentResponse> verifyAssessment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID assessmentId,
            @Valid @RequestBody CompleteSkillAssessmentRequest request
    ) {
        var assessment = assessmentService.verifyAssessment(
                jwt,
                assessmentId,
                request.assessmentNotes(),
                request.evidenceMediaIds()
        );

        return ResponseEntity.ok(
                mapper.toAdminResponse(assessment)
        );
    }

    @PostMapping("/{assessmentId}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminSkillAssessmentResponse> rejectAssessment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID assessmentId,
            @Valid @RequestBody CompleteSkillAssessmentRequest request
    ) {
        var assessment = assessmentService.rejectAssessment(
                jwt,
                assessmentId,
                request.assessmentNotes(),
                request.evidenceMediaIds()
        );

        return ResponseEntity.ok(
                mapper.toAdminResponse(assessment)
        );
    }

    @PostMapping("/{assessmentId}/require-reassessment")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminSkillAssessmentResponse> requireReassessment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID assessmentId,
            @Valid @RequestBody CompleteSkillAssessmentRequest request
    ) {
        var assessment = assessmentService.requireReassessment(
                jwt,
                assessmentId,
                request.assessmentNotes(),
                request.evidenceMediaIds(),
                request.reassessmentDueDate()
        );

        return ResponseEntity.ok(
                mapper.toAdminResponse(assessment)
        );
    }
}
