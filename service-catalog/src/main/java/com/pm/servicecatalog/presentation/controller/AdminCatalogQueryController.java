package com.pm.servicecatalog.presentation.controller;

import com.pm.contracts.catalog.ServiceQualificationRuleType;
import com.pm.servicecatalog.application.dto.*;
import com.pm.servicecatalog.domain.model.*;
import com.pm.servicecatalog.domain.ports.out.*;
import com.pm.servicecatalog.infrastructure.persistence.jpa.JpaProviderSkillProposalRepository;
import com.pm.servicecatalog.shared.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/catalog/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCatalogQueryController {

    private final ServiceCategoryRepository categoryRepository;
    private final ServiceItemRepository serviceRepository;
    private final CatalogSkillRepository skillRepository;
    private final ServiceSkillRequirementRepository requirementRepository;
    private final SkillQualificationRuleRepository ruleRepository;
    private final JpaProviderSkillProposalRepository proposalRepository;

    public AdminCatalogQueryController(
            ServiceCategoryRepository categoryRepository,
            ServiceItemRepository serviceRepository,
            CatalogSkillRepository skillRepository,
            ServiceSkillRequirementRepository requirementRepository,
            SkillQualificationRuleRepository ruleRepository,
            JpaProviderSkillProposalRepository proposalRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.serviceRepository = serviceRepository;
        this.skillRepository = skillRepository;
        this.requirementRepository = requirementRepository;
        this.ruleRepository = ruleRepository;
        this.proposalRepository = proposalRepository;
    }

    @GetMapping("/categories")
    public ApiResponse<List<CategoryResponse>> getCategories(
            @RequestParam(required = false) Boolean active
    ) {
        List<ServiceCategory> categories = categoryRepository.findAll()
                .stream()
                .filter(category -> active == null
                        || category.isActive() == active)
                .sorted(Comparator.comparing(
                        ServiceCategory::getName,
                        String.CASE_INSENSITIVE_ORDER
                ))
                .toList();

        List<ServiceItem> services = serviceRepository.findAll();

        Map<UUID, ServiceCategory> categoriesById =
                categories.stream().collect(Collectors.toMap(
                        ServiceCategory::getId,
                        Function.identity()
                ));

        List<ServiceItemResponse> serviceResponses =
                buildServiceResponses(
                        services.stream()
                                .filter(service -> categoriesById.containsKey(
                                        service.getCategoryId()
                                ))
                                .toList(),
                        categoriesById
                );

        Map<UUID, List<ServiceItemResponse>> responsesByCategory =
                serviceResponses.stream().collect(Collectors.groupingBy(
                        ServiceItemResponse::categoryId
                ));

        List<CategoryResponse> response = categories.stream()
                .map(category -> new CategoryResponse(
                        category.getId(),
                        category.getName(),
                        category.getDescription(),
                        category.isActive(),
                        responsesByCategory.getOrDefault(
                                category.getId(),
                                List.of()
                        )
                ))
                .toList();

        return ApiResponse.ok(response);
    }

    @GetMapping("/services")
    public ApiResponse<List<ServiceItemResponse>> getServices(
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) Boolean active
    ) {
        List<ServiceItem> services = serviceRepository.findAll()
                .stream()
                .filter(service -> categoryId == null
                        || service.getCategoryId().equals(categoryId))
                .filter(service -> active == null
                        || service.isActive() == active)
                .toList();

        Map<UUID, ServiceCategory> categoriesById =
                categoryRepository.findAll().stream()
                        .collect(Collectors.toMap(
                                ServiceCategory::getId,
                                Function.identity()
                        ));

        return ApiResponse.ok(
                buildServiceResponses(services, categoriesById)
        );
    }

    @GetMapping("/skills")
    public ApiResponse<List<CatalogSkillResponse>> getSkills(
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) Boolean active
    ) {
        List<CatalogSkillResponse> response = skillRepository.findAll()
                .stream()
                .filter(skill -> categoryId == null
                        || skill.getCategoryId().equals(categoryId))
                .filter(skill -> active == null
                        || skill.isActive() == active)
                .sorted(Comparator.comparing(
                        CatalogSkill::getName,
                        String.CASE_INSENSITIVE_ORDER
                ))
                .map(this::toSkillResponse)
                .toList();

        return ApiResponse.ok(response);
    }

    @GetMapping("/services/{serviceItemId}/qualification")
    public ApiResponse<ServiceQualificationResponse> getQualification(
            @PathVariable UUID serviceItemId
    ) {
        serviceRepository.findById(serviceItemId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Service item not found"
                ));

        SkillQualificationRule rule =
                ruleRepository.findByServiceItemId(serviceItemId)
                        .orElse(null);

        List<ServiceSkillRequirement> requirements =
                requirementRepository.findActiveByServiceItemId(
                        serviceItemId
                );

        List<UUID> skillIds = requirements.stream()
                .map(ServiceSkillRequirement::getSkillId)
                .toList();

        Map<UUID, CatalogSkill> skillsById =
                skillRepository.findAllActiveByIds(skillIds)
                        .stream()
                        .collect(Collectors.toMap(
                                CatalogSkill::getId,
                                Function.identity()
                        ));

        List<CatalogSkillResponse> requiredSkills =
                requirements.stream()
                        .map(requirement -> skillsById.get(
                                requirement.getSkillId()
                        ))
                        .filter(Objects::nonNull)
                        .map(this::toSkillResponse)
                        .toList();

        return ApiResponse.ok(new ServiceQualificationResponse(
                serviceItemId,
                rule == null
                        ? ServiceQualificationRuleType.ANY
                        : rule.getQualificationRule(),
                requiredSkills
        ));
    }

    @GetMapping("/skill-proposals")
    public ApiResponse<List<ProviderSkillProposalResponse>> getProposals(
            @RequestParam(required = false) ProviderSkillProposalStatus status
    ) {
        ProviderSkillProposalStatus effectiveStatus = status == null
                ? ProviderSkillProposalStatus.PENDING_REVIEW
                : status;

        List<ProviderSkillProposalResponse> response =
                proposalRepository.findAllByStatusOrderByCreatedAtAsc(
                                effectiveStatus
                        ).stream()
                        .map(this::toProposalResponse)
                        .toList();

        return ApiResponse.ok(response);
    }

    @GetMapping("/skill-proposals/{proposalId}")
    public ApiResponse<ProviderSkillProposalResponse> getProposal(
            @PathVariable UUID proposalId
    ) {
        ProviderSkillProposal proposal = proposalRepository.findById(
                proposalId
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Provider skill proposal not found"
        ));

        return ApiResponse.ok(toProposalResponse(proposal));
    }

    private List<ServiceItemResponse> buildServiceResponses(
            List<ServiceItem> services,
            Map<UUID, ServiceCategory> categoriesById
    ) {
        if (services.isEmpty()) {
            return List.of();
        }

        List<UUID> serviceIds = services.stream()
                .map(ServiceItem::getId)
                .toList();

        Map<UUID, List<ServiceSkillRequirement>> requirementsByService =
                requirementRepository.findActiveByServiceItemIds(serviceIds)
                        .stream()
                        .collect(Collectors.groupingBy(
                                ServiceSkillRequirement::getServiceItemId
                        ));

        List<UUID> skillIds = requirementsByService.values().stream()
                .flatMap(List::stream)
                .map(ServiceSkillRequirement::getSkillId)
                .distinct()
                .toList();

        Map<UUID, CatalogSkill> skillsById =
                skillRepository.findAllActiveByIds(skillIds)
                        .stream()
                        .collect(Collectors.toMap(
                                CatalogSkill::getId,
                                Function.identity()
                        ));

        return services.stream()
                .map(service -> {
                    ServiceCategory category = categoriesById.get(
                            service.getCategoryId()
                    );

                    List<CatalogSkillResponse> requiredSkills =
                            requirementsByService.getOrDefault(
                                            service.getId(),
                                            List.of()
                                    )
                                    .stream()
                                    .map(requirement -> skillsById.get(
                                            requirement.getSkillId()
                                    ))
                                    .filter(Objects::nonNull)
                                    .map(this::toSkillResponse)
                                    .toList();

                    ServiceQualificationRuleType qualificationRule =
                            ruleRepository.findByServiceItemId(service.getId())
                                    .map(SkillQualificationRule::getQualificationRule)
                                    .orElse(ServiceQualificationRuleType.ANY);

                    return new ServiceItemResponse(
                            service.getId(),
                            service.getName(),
                            service.getDescription(),
                            service.getCategoryId(),
                            category == null ? null : category.getName(),
                            service.isActive(),
                            qualificationRule,
                            requiredSkills
                    );
                })
                .toList();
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

    private ProviderSkillProposalResponse toProposalResponse(
            ProviderSkillProposal proposal
    ) {
        return new ProviderSkillProposalResponse(
                proposal.getId(),
                proposal.getProviderId(),
                proposal.getCategoryId(),
                proposal.getProposedSkillName(),
                proposal.getDescription(),
                proposal.getStatus(),
                proposal.getCanonicalSkillId(),
                proposal.getReviewerUserId(),
                proposal.getReviewNote(),
                proposal.getCreatedAt(),
                proposal.getUpdatedAt()
        );
    }
}