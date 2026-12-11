package com.pm.servicecatalog.application.service;

import com.pm.contracts.catalog.ServiceQualificationRuleType;
import com.pm.servicecatalog.application.dto.CatalogSkillResponse;
import com.pm.servicecatalog.application.dto.CategoryResponse;
import com.pm.servicecatalog.application.dto.ServiceItemResponse;
import com.pm.servicecatalog.domain.model.*;
import com.pm.servicecatalog.domain.ports.in.GetCatalogUseCase;
import com.pm.servicecatalog.domain.ports.out.*;
import com.pm.servicecatalog.shared.exception.CategoryNotFoundException;
import com.pm.servicecatalog.shared.exception.ServiceNotFoundException;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class GetCatalogService implements GetCatalogUseCase {

    private final ServiceCategoryRepository categoryRepository;
    private final ServiceItemRepository serviceRepository;
    private final ServiceSkillRequirementRepository requirementRepository;
    private final CatalogSkillRepository skillRepository;
    private final SkillQualificationRuleRepository ruleRepository;

    public GetCatalogService(
            ServiceCategoryRepository categoryRepository,
            ServiceItemRepository serviceRepository,
            ServiceSkillRequirementRepository requirementRepository,
            CatalogSkillRepository skillRepository,
            SkillQualificationRuleRepository ruleRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.serviceRepository = serviceRepository;
        this.requirementRepository = requirementRepository;
        this.skillRepository = skillRepository;
        this.ruleRepository = ruleRepository;
    }

    @Override
    public List<CategoryResponse> getAllCategories() {
        return categoryRepository.findAllActive()
                .stream()
                .map(category -> new CategoryResponse(
                        category.getId(),
                        category.getName(),
                        category.getDescription(),
                        category.isActive(),
                        List.of()
                ))
                .toList();
    }

    @Override
    public List<CategoryResponse> getCategoriesByIds(List<UUID> ids) {
        return categoryRepository.findAllActiveById(ids)
                .stream()
                .map(category -> new CategoryResponse(
                        category.getId(),
                        category.getName(),
                        category.getDescription(),
                        category.isActive(),
                        List.of()
                ))
                .toList();
    }

    @Override
    public CategoryResponse getCategoryWithServices(UUID categoryId) {

        ServiceCategory category =
                categoryRepository.findActiveById(categoryId)
                        .orElseThrow(
                                () -> new CategoryNotFoundException(categoryId)
                        );

        List<ServiceItem> services =
                serviceRepository.findByCategoryIdAndActiveTrue(categoryId);

        List<UUID> serviceIds = services.stream()
                .map(ServiceItem::getId)
                .toList();

        Map<UUID, List<ServiceSkillRequirement>> requirementsByService =
                requirementRepository.findActiveByServiceItemIds(serviceIds)
                        .stream()
                        .collect(Collectors.groupingBy(
                                ServiceSkillRequirement::getServiceItemId
                        ));

        Set<UUID> allSkillIds = requirementsByService.values()
                .stream()
                .flatMap(List::stream)
                .map(ServiceSkillRequirement::getSkillId)
                .collect(Collectors.toSet());

        Map<UUID, CatalogSkill> skillsById =
                skillRepository.findAllActiveByIds(
                                new ArrayList<>(allSkillIds)
                        )
                        .stream()
                        .collect(Collectors.toMap(
                                CatalogSkill::getId,
                                Function.identity()
                        ));

        List<ServiceItemResponse> serviceResponses =
                services.stream()
                        .map(service -> toResponse(
                                service,
                                category.getName(),
                                requirementsByService.getOrDefault(
                                        service.getId(),
                                        List.of()
                                ),
                                skillsById
                        ))
                        .toList();

        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription(),
                category.isActive(),
                serviceResponses
        );
    }

    @Override
    public ServiceItemResponse getServiceById(UUID serviceId) {

        ServiceItem service =
                serviceRepository.findByIdAndActiveTrue(serviceId)
                        .orElseThrow(
                                () -> new ServiceNotFoundException(serviceId)
                        );

        ServiceCategory category =
                categoryRepository.findActiveById(service.getCategoryId())
                        .orElseThrow(
                                () -> new CategoryNotFoundException(
                                        service.getCategoryId()
                                )
                        );

        List<ServiceSkillRequirement> requirements =
                requirementRepository.findActiveByServiceItemId(serviceId);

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

        return toResponse(
                service,
                category.getName(),
                requirements,
                skillsById
        );
    }

    private ServiceItemResponse toResponse(
            ServiceItem service,
            String categoryName,
            List<ServiceSkillRequirement> requirements,
            Map<UUID, CatalogSkill> skillsById
    ) {
        List<CatalogSkillResponse> skills =
                requirements.stream()
                        .map(requirement ->
                                skillsById.get(requirement.getSkillId())
                        )
                        .filter(Objects::nonNull)
                        .map(skill -> new CatalogSkillResponse(
                                skill.getId(),
                                skill.getCategoryId(),
                                skill.getName(),
                                skill.getDescription(),
                                skill.isActive()
                        ))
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
                categoryName,
                service.isActive(),
                qualificationRule,
                skills
        );
    }
}