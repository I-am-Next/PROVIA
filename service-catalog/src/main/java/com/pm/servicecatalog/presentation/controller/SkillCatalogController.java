package com.pm.servicecatalog.presentation.controller;

import com.pm.contracts.catalog.*;
import com.pm.contracts.provider.ProviderSkillProposalReviewedEvent;
import com.pm.contracts.provider.SkillProposalStatus;
import com.pm.servicecatalog.application.dto.CatalogSkillResponse;
import com.pm.servicecatalog.application.dto.ServiceQualificationResponse;
import com.pm.servicecatalog.application.event.DomainEventPublisher;
import com.pm.servicecatalog.domain.model.*;
import com.pm.servicecatalog.domain.ports.out.*;
import com.pm.servicecatalog.infrastructure.persistence.jpa.JpaProviderSkillProposalRepository;
import com.pm.servicecatalog.shared.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

@RestController
public class SkillCatalogController {

    private final CatalogSkillRepository skillRepository;
    private final ServiceSkillRequirementRepository requirementRepository;
    private final SkillQualificationRuleRepository ruleRepository;
    private final ServiceCategoryRepository categoryRepository;
    private final ServiceItemRepository serviceRepository;
    private final JpaProviderSkillProposalRepository proposalRepository;
    private final DomainEventPublisher eventPublisher;

    public SkillCatalogController(
            CatalogSkillRepository skillRepository,
            ServiceSkillRequirementRepository requirementRepository,
            SkillQualificationRuleRepository ruleRepository,
            ServiceCategoryRepository categoryRepository,
            ServiceItemRepository serviceRepository,
            JpaProviderSkillProposalRepository proposalRepository,
            DomainEventPublisher eventPublisher
    ) {
        this.skillRepository = skillRepository;
        this.requirementRepository = requirementRepository;
        this.ruleRepository = ruleRepository;
        this.categoryRepository = categoryRepository;
        this.serviceRepository = serviceRepository;
        this.proposalRepository = proposalRepository;
        this.eventPublisher = eventPublisher;
    }

    // =========================================================
    // CREATE CANONICAL SKILL
    // =========================================================

    @PostMapping("/catalog/admin/categories/{categoryId}/skills")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ApiResponse<CatalogSkillResponse> createSkill(
            @PathVariable UUID categoryId,
            @Valid @RequestBody SkillRequest request
    ) {
        categoryRepository.findActiveById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Active category not found"
                ));

        String normalizedName = request.name()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (skillRepository.findByCategoryIdAndNormalizedName(
                categoryId,
                normalizedName
        ).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A skill with this name already exists in this category"
            );
        }

        CatalogSkill skill = CatalogSkill.create(
                categoryId,
                request.name(),
                request.description()
        );

        CatalogSkill saved = skillRepository.save(skill);

        eventPublisher.publish(new SkillCreatedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                saved.getId(),
                saved.getCategoryId(),
                saved.getName(),
                saved.getDescription(),
                saved.isActive()
        ));

        return ApiResponse.ok(toSkillResponse(saved));
    }

    // =========================================================
    // UPDATE CANONICAL SKILL
    // =========================================================

    @PutMapping("/catalog/admin/skills/{skillId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ApiResponse<CatalogSkillResponse> updateSkill(
            @PathVariable UUID skillId,
            @Valid @RequestBody SkillRequest request
    ) {
        CatalogSkill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Skill not found"
                ));

        categoryRepository.findActiveById(request.categoryId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Active category not found"
                ));

        String normalizedName = request.name()
                .trim()
                .toLowerCase(Locale.ROOT);

        skillRepository.findByCategoryIdAndNormalizedName(
                        request.categoryId(),
                        normalizedName
                ).filter(existing -> !existing.getId().equals(skillId))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "A skill with this name already exists in this category"
                    );
                });

        skill.update(
                request.categoryId(),
                request.name(),
                request.description()
        );

        CatalogSkill saved = skillRepository.save(skill);

        eventPublisher.publish(new SkillUpdatedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                saved.getId(),
                saved.getCategoryId(),
                saved.getName(),
                saved.getDescription(),
                saved.isActive()
        ));

        return ApiResponse.ok(toSkillResponse(saved));
    }

    // =========================================================
    // LIST ACTIVE SKILLS IN CATEGORY
    // =========================================================

    @GetMapping("/catalog/categories/{categoryId}/skills")
    public ApiResponse<List<CatalogSkillResponse>> getCategorySkills(
            @PathVariable UUID categoryId
    ) {
        categoryRepository.findActiveById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Category not found"
                ));

        List<CatalogSkillResponse> response =
                skillRepository.findByCategoryIdAndActiveTrue(categoryId)
                        .stream()
                        .map(this::toSkillResponse)
                        .toList();

        return ApiResponse.ok(response);
    }

    // =========================================================
    // CONFIGURE SERVICE QUALIFICATION
    // =========================================================

    @PutMapping("/catalog/admin/services/{serviceItemId}/qualification")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ApiResponse<ServiceQualificationResponse> configureQualification(
            @PathVariable UUID serviceItemId,
            @Valid @RequestBody QualificationRequest request
    ) {
        ServiceItem service = serviceRepository.findById(serviceItemId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Service item not found"
                ));

        if (!service.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot configure qualification for an inactive service"
            );
        }

        categoryRepository.findActiveById(service.getCategoryId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Service category is inactive"
                ));

        List<UUID> requestedSkillIds = request.skillIds()
                .stream()
                .distinct()
                .toList();

        if (requestedSkillIds.size() != request.skillIds().size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duplicate skill IDs are not allowed"
            );
        }

        if (requestedSkillIds.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one required skill must be configured"
            );
        }

        List<CatalogSkill> skills =
                skillRepository.findAllActiveByIds(requestedSkillIds);

        if (skills.size() != requestedSkillIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "One or more skills do not exist or are inactive"
            );
        }

        boolean wrongCategory = skills.stream()
                .anyMatch(skill ->
                        !skill.getCategoryId().equals(service.getCategoryId())
                );

        if (wrongCategory) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Every required skill must belong to the service category"
            );
        }

        /*
         * Remove the previous mapping rows and publish deletion events.
         * The replacement rows are inserted in the same transaction.
         */
        List<ServiceSkillRequirement> oldRequirements =
                requirementRepository.findActiveByServiceItemId(serviceItemId);

        for (ServiceSkillRequirement old : oldRequirements) {
            eventPublisher.publish(new SkillServiceMappingDeletedEvent(
                    UUID.randomUUID(),
                    1,
                    Instant.now(),
                    old.getId(),
                    old.getSkillId(),
                    old.getServiceItemId()
            ));
        }

        requirementRepository.deleteByServiceItemId(serviceItemId);

        List<ServiceSkillRequirement> newRequirements =
                requestedSkillIds.stream()
                        .map(skillId -> ServiceSkillRequirement.create(
                                serviceItemId,
                                skillId
                        ))
                        .toList();

        List<ServiceSkillRequirement> savedRequirements =
                requirementRepository.saveAll(newRequirements);

        for (ServiceSkillRequirement saved : savedRequirements) {
            eventPublisher.publish(new SkillServiceMappingCreatedEvent(
                    UUID.randomUUID(),
                    1,
                    Instant.now(),
                    saved.getId(),
                    saved.getSkillId(),
                    saved.getServiceItemId(),
                    saved.isActive()
            ));
        }

        Optional<SkillQualificationRule> existingRule =
                ruleRepository.findByServiceItemId(serviceItemId);

        SkillQualificationRule rule;

        if (existingRule.isPresent()) {
            rule = existingRule.get();
            rule.update(request.qualificationRule());
        } else {
            rule = SkillQualificationRule.create(
                    serviceItemId,
                    request.qualificationRule()
            );
        }

        ruleRepository.save(rule);

        eventPublisher.publish(new ServiceQualificationRuleUpdatedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                serviceItemId,
                request.qualificationRule()
        ));

        return ApiResponse.ok(
                buildQualificationResponse(serviceItemId)
        );
    }

    // =========================================================
    // GET SERVICE QUALIFICATION
    // =========================================================

    @GetMapping("/catalog/services/{serviceItemId}/qualification")
    public ApiResponse<ServiceQualificationResponse> getQualification(
            @PathVariable UUID serviceItemId
    ) {
        serviceRepository.findByIdAndActiveTrue(serviceItemId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Active service not found"
                ));

        return ApiResponse.ok(
                buildQualificationResponse(serviceItemId)
        );
    }

    // =========================================================
    // REVIEW PROVIDER SKILL PROPOSAL
    // =========================================================

    @PostMapping("/catalog/admin/skill-proposals/{proposalId}/review")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ApiResponse<ProposalReviewResponse> reviewProposal(
            @PathVariable UUID proposalId,
            @Valid @RequestBody ProposalReviewRequest request
    ) {
        ProviderSkillProposal proposal =
                proposalRepository.findByIdAndStatus(
                        proposalId,
                        ProviderSkillProposalStatus.PENDING_REVIEW
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Pending provider skill proposal not found"
                ));

        String reviewerUserId = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        UUID canonicalSkillId = null;

        SkillProposalStatus contractStatus;

        switch (request.status()) {
            case APPROVED -> {
                CatalogSkill canonicalSkill;

                if (request.canonicalSkillId() != null) {
                    canonicalSkill = skillRepository
                            .findByIdAndActiveTrue(request.canonicalSkillId())
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.BAD_REQUEST,
                                    "Selected canonical skill does not exist or is inactive"
                            ));

                    if (!canonicalSkill.getCategoryId()
                            .equals(proposal.getCategoryId())) {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Canonical skill must belong to the proposal category"
                        );
                    }
                } else {
                    String normalizedName = proposal.getProposedSkillName()
                            .trim()
                            .toLowerCase(Locale.ROOT);

                    canonicalSkill = skillRepository
                            .findByCategoryIdAndNormalizedName(
                                    proposal.getCategoryId(),
                                    normalizedName
                            )
                            .orElseGet(() -> skillRepository.save(
                                    CatalogSkill.create(
                                            proposal.getCategoryId(),
                                            proposal.getProposedSkillName(),
                                            proposal.getDescription()
                                    )
                            ));

                    if (!canonicalSkill.isActive()) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "The matching canonical skill is inactive"
                        );
                    }

                    /*
                     * Publish a skill-created event only if this request
                     * actually created the canonical skill.
                     */
                    if (canonicalSkill.getCreatedAt() != null
                            && canonicalSkill.getUpdatedAt() != null
                            && canonicalSkill.getCreatedAt()
                            .equals(canonicalSkill.getUpdatedAt())) {
                        eventPublisher.publish(new SkillCreatedEvent(
                                UUID.randomUUID(),
                                1,
                                Instant.now(),
                                canonicalSkill.getId(),
                                canonicalSkill.getCategoryId(),
                                canonicalSkill.getName(),
                                canonicalSkill.getDescription(),
                                canonicalSkill.isActive()
                        ));
                    }
                }

                canonicalSkillId = canonicalSkill.getId();

                proposal.approve(
                        canonicalSkillId,
                        reviewerUserId,
                        request.reviewNote()
                );

                contractStatus = SkillProposalStatus.APPROVED;
            }

            case DUPLICATE -> {
                if (request.canonicalSkillId() == null) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "A canonical skill ID is required for duplicate proposals"
                    );
                }

                CatalogSkill existingSkill = skillRepository
                        .findByIdAndActiveTrue(request.canonicalSkillId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Canonical skill does not exist or is inactive"
                        ));

                if (!existingSkill.getCategoryId()
                        .equals(proposal.getCategoryId())) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Canonical skill must belong to the proposal category"
                    );
                }

                canonicalSkillId = existingSkill.getId();

                proposal.markDuplicate(
                        canonicalSkillId,
                        reviewerUserId,
                        request.reviewNote()
                );

                contractStatus = SkillProposalStatus.DUPLICATE;
            }

            case REJECTED -> {
                proposal.reject(reviewerUserId, request.reviewNote());
                contractStatus = SkillProposalStatus.REJECTED;
            }

            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported proposal review status"
            );
        }

        proposalRepository.save(proposal);

        eventPublisher.publish(new ProviderSkillProposalReviewedEvent(
                UUID.randomUUID(),
                1,
                Instant.now(),
                proposal.getId(),
                proposal.getProviderId(),
                proposal.getCategoryId(),
                proposal.getProposedSkillName(),
                contractStatus,
                canonicalSkillId,
                reviewerUserId,
                request.reviewNote()
        ));

        return ApiResponse.ok(new ProposalReviewResponse(
                proposal.getId(),
                proposal.getStatus().name(),
                proposal.getCanonicalSkillId()
        ));
    }

    // =========================================================
    // RESPONSE BUILDERS
    // =========================================================

    private ServiceQualificationResponse buildQualificationResponse(
            UUID serviceItemId
    ) {
        SkillQualificationRule rule =
                ruleRepository.findByServiceItemId(serviceItemId)
                        .orElse(null);

        var requirements =
                requirementRepository.findActiveByServiceItemId(serviceItemId);

        List<UUID> skillIds = requirements.stream()
                .map(ServiceSkillRequirement::getSkillId)
                .toList();

        Map<UUID, CatalogSkill> skillsById =
                new HashMap<>();

        skillRepository.findAllActiveByIds(skillIds)
                .forEach(skill -> skillsById.put(skill.getId(), skill));

        List<CatalogSkillResponse> skillResponses =
                requirements.stream()
                        .map(requirement -> skillsById.get(
                                requirement.getSkillId()
                        ))
                        .filter(Objects::nonNull)
                        .map(this::toSkillResponse)
                        .toList();

        return new ServiceQualificationResponse(
                serviceItemId,
                rule == null
                        ? ServiceQualificationRuleType.ANY
                        : rule.getQualificationRule(),
                skillResponses
        );
    }

    private CatalogSkillResponse toSkillResponse(CatalogSkill skill) {
        return new CatalogSkillResponse(
                skill.getId(),
                skill.getCategoryId(),
                skill.getName(),
                skill.getDescription(),
                skill.isActive()
        );
    }

    // =========================================================
    // REQUEST / RESPONSE RECORDS
    // =========================================================

    public record SkillRequest(
            @NotNull UUID categoryId,
            @NotBlank String name,
            String description
    ) {
    }

    public record QualificationRequest(
            @NotEmpty List<@NotNull UUID> skillIds,
            @NotNull ServiceQualificationRuleType qualificationRule
    ) {
    }

    public record ProposalReviewRequest(
            @NotNull ProposalReviewStatus status,
            UUID canonicalSkillId,
            String reviewNote
    ) {
    }

    public enum ProposalReviewStatus {
        APPROVED,
        REJECTED,
        DUPLICATE
    }

    public record ProposalReviewResponse(
            UUID proposalId,
            String status,
            UUID canonicalSkillId
    ) {
    }
}