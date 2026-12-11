
package com.pm.servicecatalog;

import com.pm.contracts.catalog.ServiceQualificationRuleType;
import com.pm.servicecatalog.application.dto.CategoryResponse;
import com.pm.servicecatalog.application.dto.CreateCategoryRequest;
import com.pm.servicecatalog.application.dto.CreateServiceRequest;
import com.pm.servicecatalog.application.dto.ServiceItemResponse;
import com.pm.servicecatalog.application.dto.UpdateCategoryRequest;
import com.pm.servicecatalog.application.dto.UpdateServiceRequest;
import com.pm.servicecatalog.application.event.DomainEventPublisher;
import com.pm.servicecatalog.application.service.CreateCategoryService;
import com.pm.servicecatalog.application.service.CreateServiceItemService;
import com.pm.servicecatalog.application.service.DeleteCategoryService;
import com.pm.servicecatalog.application.service.DeleteServiceItemService;
import com.pm.servicecatalog.application.service.GetCatalogService;
import com.pm.servicecatalog.application.service.UpdateCategoryService;
import com.pm.servicecatalog.application.service.UpdateServiceItemService;
import com.pm.servicecatalog.domain.model.CatalogSkill;
import com.pm.servicecatalog.domain.model.ServiceCategory;
import com.pm.servicecatalog.domain.model.ServiceItem;
import com.pm.servicecatalog.domain.model.ServiceSkillRequirement;
import com.pm.servicecatalog.domain.model.SkillQualificationRule;
import com.pm.servicecatalog.domain.ports.out.CatalogSkillRepository;
import com.pm.servicecatalog.domain.ports.out.ServiceCategoryRepository;
import com.pm.servicecatalog.domain.ports.out.ServiceItemRepository;
import com.pm.servicecatalog.domain.ports.out.ServiceSkillRequirementRepository;
import com.pm.servicecatalog.domain.ports.out.SkillQualificationRuleRepository;
import com.pm.servicecatalog.shared.exception.CategoryNotFoundException;
import com.pm.servicecatalog.shared.exception.ServiceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ApplicationServiceTest {

    @Mock
    private ServiceCategoryRepository categoryRepository;

    @Mock
    private ServiceItemRepository serviceRepository;

    @Mock
    private CatalogSkillRepository skillRepository;

    @Mock
    private ServiceSkillRequirementRepository requirementRepository;

    @Mock
    private SkillQualificationRuleRepository ruleRepository;

    @Mock
    private DomainEventPublisher eventPublisher;

    private AutoCloseable mocks;

    private CreateCategoryService createCategoryService;
    private UpdateCategoryService updateCategoryService;
    private DeleteCategoryService deleteCategoryService;

    private CreateServiceItemService createServiceItemService;
    private UpdateServiceItemService updateServiceItemService;
    private DeleteServiceItemService deleteServiceItemService;

    private GetCatalogService getCatalogService;

    @BeforeEach
    void setUp() {

        mocks = MockitoAnnotations.openMocks(this);

        createCategoryService =
                new CreateCategoryService(
                        categoryRepository,
                        eventPublisher
                );

        updateCategoryService =
                new UpdateCategoryService(
                        categoryRepository,
                        eventPublisher
                );

        deleteCategoryService =
                new DeleteCategoryService(
                        categoryRepository,
                        eventPublisher
                );

        createServiceItemService =
                new CreateServiceItemService(
                        serviceRepository,
                        categoryRepository,
                        eventPublisher
                );

        updateServiceItemService =
                new UpdateServiceItemService(
                        serviceRepository,
                        categoryRepository,
                        eventPublisher
                );

        deleteServiceItemService =
                new DeleteServiceItemService(
                        serviceRepository,
                        eventPublisher
                );

        getCatalogService =
                new GetCatalogService(
                        categoryRepository,
                        serviceRepository,
                        requirementRepository,
                        skillRepository,
                        ruleRepository
                );
    }

    // =========================================================
    // CATEGORY TESTS
    // =========================================================

    @Test
    void createCategory_shouldSavePublishEventAndReturnResponse() {

        UUID categoryId = UUID.randomUUID();

        when(categoryRepository.save(any(ServiceCategory.class)))
                .thenAnswer(invocation -> {

                    ServiceCategory category = invocation.getArgument(0);

                    ReflectionTestUtils.setField(
                            category,
                            "id",
                            categoryId
                    );

                    return category;
                });

        CategoryResponse response =
                createCategoryService.createCategory(
                        new CreateCategoryRequest(
                                "Plumbing",
                                "Plumbing services"
                        )
                );

        assertNotNull(response);
        assertEquals(categoryId, response.id());
        assertEquals("Plumbing", response.name());
        assertEquals(
                "Plumbing services",
                response.description()
        );
        assertTrue(response.active());
        assertNotNull(response.services());
        assertTrue(response.services().isEmpty());

        ArgumentCaptor<ServiceCategory> captor =
                ArgumentCaptor.forClass(ServiceCategory.class);

        verify(categoryRepository).save(captor.capture());

        ServiceCategory saved = captor.getValue();

        assertEquals("Plumbing", saved.getName());
        assertEquals(
                "Plumbing services",
                saved.getDescription()
        );
        assertTrue(saved.isActive());

        verify(eventPublisher).publish(any());
    }

    @Test
    void updateCategory_shouldUpdateSaveAndPublishEvent() {

        UUID categoryId = UUID.randomUUID();

        ServiceCategory category =
                ServiceCategory.create(
                        "Plumbing",
                        "Old description"
                );

        ReflectionTestUtils.setField(
                category,
                "id",
                categoryId
        );

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(category));

        when(categoryRepository.save(category))
                .thenReturn(category);

        CategoryResponse response =
                updateCategoryService.updateCategory(
                        categoryId,
                        new UpdateCategoryRequest(
                                "Electrical",
                                "Electrical services"
                        )
                );

        assertEquals("Electrical", response.name());
        assertEquals(
                "Electrical services",
                response.description()
        );
        assertTrue(response.active());

        verify(categoryRepository).findById(categoryId);
        verify(categoryRepository).save(category);
        verify(eventPublisher).publish(any());
    }

    @Test
    void updateCategory_shouldThrowWhenCategoryDoesNotExist() {

        UUID categoryId = UUID.randomUUID();

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.empty());

        assertThrows(
                CategoryNotFoundException.class,
                () -> updateCategoryService.updateCategory(
                        categoryId,
                        new UpdateCategoryRequest(
                                "Electrical",
                                "Electrical services"
                        )
                )
        );

        verify(categoryRepository, never()).save(any());
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void deleteCategory_shouldDeactivateSaveAndPublishEvent() {

        UUID categoryId = UUID.randomUUID();

        ServiceCategory category =
                ServiceCategory.create(
                        "Plumbing",
                        "Plumbing services"
                );

        ReflectionTestUtils.setField(
                category,
                "id",
                categoryId
        );

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(category));

        when(categoryRepository.save(category))
                .thenReturn(category);

        deleteCategoryService.deleteCategory(categoryId);

        assertFalse(category.isActive());

        verify(categoryRepository).save(category);
        verify(eventPublisher).publish(any());
    }

    // =========================================================
    // SERVICE ITEM TESTS
    // =========================================================

    @Test
    void createService_shouldRequireExistingActiveCategory() {

        UUID categoryId = UUID.randomUUID();

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.empty());

        assertThrows(
                CategoryNotFoundException.class,
                () -> createServiceItemService.createService(
                        new CreateServiceRequest(
                                "Pipe Repair",
                                "Repair pipes",
                                categoryId
                        )
                )
        );

        verify(serviceRepository, never()).save(any());
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void createService_shouldRejectInactiveCategory() {

        UUID categoryId = UUID.randomUUID();

        ServiceCategory category =
                ServiceCategory.create(
                        "Plumbing",
                        "Plumbing services"
                );

        category.deactivate();

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(category));

        assertThrows(
                CategoryNotFoundException.class,
                () -> createServiceItemService.createService(
                        new CreateServiceRequest(
                                "Pipe Repair",
                                "Repair pipes",
                                categoryId
                        )
                )
        );

        verify(serviceRepository, never()).save(any());
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void createService_shouldSavePublishEventAndReturnResponse() {

        UUID categoryId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();

        ServiceCategory category =
                ServiceCategory.create(
                        "Plumbing",
                        "Plumbing services"
                );

        ReflectionTestUtils.setField(
                category,
                "id",
                categoryId
        );

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(category));

        when(serviceRepository.save(any(ServiceItem.class)))
                .thenAnswer(invocation -> {

                    ServiceItem service = invocation.getArgument(0);

                    ReflectionTestUtils.setField(
                            service,
                            "id",
                            serviceId
                    );

                    return service;
                });

        ServiceItemResponse response =
                createServiceItemService.createService(
                        new CreateServiceRequest(
                                "Pipe Repair",
                                "Repair damaged pipes",
                                categoryId
                        )
                );

        assertNotNull(response);
        assertEquals(serviceId, response.id());
        assertEquals("Pipe Repair", response.name());
        assertEquals(
                "Repair damaged pipes",
                response.description()
        );
        assertEquals(categoryId, response.categoryId());
        assertEquals("Plumbing", response.categoryName());
        assertTrue(response.active());

        assertEquals(
                ServiceQualificationRuleType.ANY,
                response.qualificationRule()
        );

        assertNotNull(response.requiredSkills());
        assertTrue(response.requiredSkills().isEmpty());

        verify(serviceRepository).save(any(ServiceItem.class));
        verify(eventPublisher).publish(any());
    }

    @Test
    void updateService_shouldUpdateSaveAndPublishEvent() {

        UUID serviceId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        ServiceCategory category =
                ServiceCategory.create(
                        "Electrical",
                        "Electrical services"
                );

        ReflectionTestUtils.setField(
                category,
                "id",
                categoryId
        );

        ServiceItem service =
                ServiceItem.create(
                        "Old Service",
                        "Old description",
                        categoryId
                );

        ReflectionTestUtils.setField(
                service,
                "id",
                serviceId
        );

        when(serviceRepository.findById(serviceId))
                .thenReturn(Optional.of(service));

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(category));

        when(serviceRepository.save(service))
                .thenReturn(service);

        ServiceItemResponse response =
                updateServiceItemService.updateService(
                        serviceId,
                        new UpdateServiceRequest(
                                "New Service",
                                "New description",
                                categoryId
                        )
                );

        assertEquals(serviceId, response.id());
        assertEquals("New Service", response.name());
        assertEquals(
                "New description",
                response.description()
        );
        assertEquals(categoryId, response.categoryId());
        assertEquals("Electrical", response.categoryName());

        verify(serviceRepository).save(service);
        verify(eventPublisher).publish(any());
    }

    @Test
    void updateService_shouldThrowWhenServiceDoesNotExist() {

        UUID serviceId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        when(serviceRepository.findById(serviceId))
                .thenReturn(Optional.empty());

        assertThrows(
                ServiceNotFoundException.class,
                () -> updateServiceItemService.updateService(
                        serviceId,
                        new UpdateServiceRequest(
                                "New Service",
                                "New description",
                                categoryId
                        )
                )
        );

        verify(serviceRepository, never()).save(any());
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void updateService_shouldRejectInactiveCategory() {

        UUID serviceId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        ServiceItem service =
                ServiceItem.create(
                        "Old Service",
                        "Old description",
                        categoryId
                );

        ReflectionTestUtils.setField(
                service,
                "id",
                serviceId
        );

        ServiceCategory category =
                ServiceCategory.create(
                        "Electrical",
                        "Electrical services"
                );

        category.deactivate();

        when(serviceRepository.findById(serviceId))
                .thenReturn(Optional.of(service));

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(category));

        assertThrows(
                CategoryNotFoundException.class,
                () -> updateServiceItemService.updateService(
                        serviceId,
                        new UpdateServiceRequest(
                                "New Service",
                                "New description",
                                categoryId
                        )
                )
        );

        verify(serviceRepository, never()).save(any());
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void deleteService_shouldDeactivateSaveAndPublishEvent() {

        UUID serviceId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        ServiceItem service =
                ServiceItem.create(
                        "Pipe Repair",
                        "Repair pipes",
                        categoryId
                );

        ReflectionTestUtils.setField(
                service,
                "id",
                serviceId
        );

        when(serviceRepository.findById(serviceId))
                .thenReturn(Optional.of(service));

        when(serviceRepository.save(service))
                .thenReturn(service);

        deleteServiceItemService.deleteService(serviceId);

        assertFalse(service.isActive());

        verify(serviceRepository).save(service);
        verify(eventPublisher).publish(any());
    }

    // =========================================================
    // CATEGORY DISCOVERY TESTS
    // =========================================================

    @Test
    void getCatalog_shouldReturnOnlyActiveCategories() {

        UUID categoryId = UUID.randomUUID();

        ServiceCategory category =
                ServiceCategory.create(
                        "Plumbing",
                        "Plumbing services"
                );

        ReflectionTestUtils.setField(
                category,
                "id",
                categoryId
        );

        when(categoryRepository.findAllActive())
                .thenReturn(List.of(category));

        List<CategoryResponse> result =
                getCatalogService.getAllCategories();

        assertEquals(1, result.size());
        assertEquals(categoryId, result.get(0).id());
        assertEquals("Plumbing", result.get(0).name());
        assertTrue(result.get(0).active());
    }

    @Test
    void getCategoriesByIds_shouldReturnMatchingActiveCategories() {

        UUID categoryId = UUID.randomUUID();

        ServiceCategory category =
                ServiceCategory.create(
                        "Plumbing",
                        "Plumbing services"
                );

        ReflectionTestUtils.setField(
                category,
                "id",
                categoryId
        );

        when(categoryRepository.findAllActiveById(
                List.of(categoryId)
        )).thenReturn(List.of(category));

        List<CategoryResponse> result =
                getCatalogService.getCategoriesByIds(
                        List.of(categoryId)
                );

        assertEquals(1, result.size());
        assertEquals(categoryId, result.get(0).id());

        verify(categoryRepository).findAllActiveById(
                List.of(categoryId)
        );
    }

    // =========================================================
    // SERVICE QUALIFICATION DISCOVERY TESTS
    // =========================================================

    @Test
    void getCategoryWithServices_shouldReturnActiveServicesAndQualifications() {

        UUID categoryId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();

        ServiceCategory category =
                ServiceCategory.create(
                        "Plumbing",
                        "Plumbing services"
                );

        ReflectionTestUtils.setField(
                category,
                "id",
                categoryId
        );

        ServiceItem service =
                ServiceItem.create(
                        "Pipe Repair",
                        "Repair damaged pipes",
                        categoryId
                );

        ReflectionTestUtils.setField(
                service,
                "id",
                serviceId
        );

        CatalogSkill skill = CatalogSkill.create(
                categoryId,
                "Pipe Installation",
                "Installation of water pipes"
        );

        ReflectionTestUtils.setField(
                skill,
                "id",
                skillId
        );

        ServiceSkillRequirement requirement =
                ServiceSkillRequirement.create(
                        serviceId,
                        skillId
                );

        when(categoryRepository.findActiveById(categoryId))
                .thenReturn(Optional.of(category));

        when(serviceRepository.findByCategoryIdAndActiveTrue(categoryId))
                .thenReturn(List.of(service));

        when(requirementRepository.findActiveByServiceItemIds(
                List.of(serviceId)
        )).thenReturn(List.of(requirement));

        when(skillRepository.findAllActiveByIds(
                List.of(skillId)
        )).thenReturn(List.of(skill));

        when(ruleRepository.findByServiceItemId(serviceId))
                .thenReturn(Optional.empty());

        CategoryResponse result =
                getCatalogService.getCategoryWithServices(categoryId);

        assertEquals(categoryId, result.id());
        assertEquals("Plumbing", result.name());
        assertEquals(1, result.services().size());

        ServiceItemResponse serviceResponse =
                result.services().get(0);

        assertEquals(serviceId, serviceResponse.id());
        assertEquals("Pipe Repair", serviceResponse.name());
        assertEquals("Plumbing", serviceResponse.categoryName());
        assertTrue(serviceResponse.active());

        assertEquals(
                ServiceQualificationRuleType.ANY,
                serviceResponse.qualificationRule()
        );

        assertEquals(1, serviceResponse.requiredSkills().size());

        assertEquals(
                skillId,
                serviceResponse.requiredSkills().get(0).id()
        );

        assertEquals(
                "Pipe Installation",
                serviceResponse.requiredSkills().get(0).name()
        );
    }

    @Test
    void getCategoryWithServices_shouldReturnAllRequiredSkills() {

        UUID categoryId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        UUID firstSkillId = UUID.randomUUID();
        UUID secondSkillId = UUID.randomUUID();

        ServiceCategory category =
                ServiceCategory.create(
                        "Plumbing",
                        "Plumbing services"
                );

        ReflectionTestUtils.setField(
                category,
                "id",
                categoryId
        );

        ServiceItem service =
                ServiceItem.create(
                        "Complete Plumbing",
                        "General plumbing",
                        categoryId
                );

        ReflectionTestUtils.setField(
                service,
                "id",
                serviceId
        );

        CatalogSkill firstSkill = CatalogSkill.create(
                categoryId,
                "Pipe Installation",
                "Pipe installation"
        );

        CatalogSkill secondSkill = CatalogSkill.create(
                categoryId,
                "Leak Detection",
                "Leak detection"
        );

        ReflectionTestUtils.setField(
                firstSkill,
                "id",
                firstSkillId
        );

        ReflectionTestUtils.setField(
                secondSkill,
                "id",
                secondSkillId
        );

        ServiceSkillRequirement firstRequirement =
                ServiceSkillRequirement.create(
                        serviceId,
                        firstSkillId
                );

        ServiceSkillRequirement secondRequirement =
                ServiceSkillRequirement.create(
                        serviceId,
                        secondSkillId
                );

        when(categoryRepository.findActiveById(categoryId))
                .thenReturn(Optional.of(category));

        when(serviceRepository.findByCategoryIdAndActiveTrue(categoryId))
                .thenReturn(List.of(service));

        when(requirementRepository.findActiveByServiceItemIds(
                List.of(serviceId)
        )).thenReturn(List.of(
                firstRequirement,
                secondRequirement
        ));

        when(skillRepository.findAllActiveByIds(
                anyList()
        )).thenReturn(List.of(
                firstSkill,
                secondSkill
        ));

        when(ruleRepository.findByServiceItemId(serviceId))
                .thenReturn(Optional.empty());

        CategoryResponse result =
                getCatalogService.getCategoryWithServices(categoryId);

        ServiceItemResponse response = result.services().get(0);

        assertEquals(2, response.requiredSkills().size());

        assertTrue(
                response.requiredSkills().stream()
                        .anyMatch(skill ->
                                skill.id().equals(firstSkillId)
                        )
        );

        assertTrue(
                response.requiredSkills().stream()
                        .anyMatch(skill ->
                                skill.id().equals(secondSkillId)
                        )
        );
    }

    @Test
    void getCategoryWithServices_shouldReturnEmptySkillsWhenNoRequirementsExist() {

        UUID categoryId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();

        ServiceCategory category =
                ServiceCategory.create(
                        "Plumbing",
                        "Plumbing services"
                );

        ReflectionTestUtils.setField(
                category,
                "id",
                categoryId
        );

        ServiceItem service =
                ServiceItem.create(
                        "Pipe Repair",
                        "Repair damaged pipes",
                        categoryId
                );

        ReflectionTestUtils.setField(
                service,
                "id",
                serviceId
        );

        when(categoryRepository.findActiveById(categoryId))
                .thenReturn(Optional.of(category));

        when(serviceRepository.findByCategoryIdAndActiveTrue(categoryId))
                .thenReturn(List.of(service));

        when(requirementRepository.findActiveByServiceItemIds(
                List.of(serviceId)
        )).thenReturn(List.of());

        when(ruleRepository.findByServiceItemId(serviceId))
                .thenReturn(Optional.empty());

        CategoryResponse result =
                getCatalogService.getCategoryWithServices(categoryId);

        assertEquals(1, result.services().size());

        assertTrue(
                result.services().get(0).requiredSkills().isEmpty()
        );

        verify(skillRepository, never()).findAllActiveByIds(anyList());
    }

    @Test
    void getCategoryWithServices_shouldUseConfiguredAllRule() {

        UUID categoryId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();

        ServiceCategory category =
                ServiceCategory.create(
                        "Plumbing",
                        "Plumbing services"
                );

        ReflectionTestUtils.setField(
                category,
                "id",
                categoryId
        );

        ServiceItem service =
                ServiceItem.create(
                        "Complete Plumbing",
                        "General plumbing",
                        categoryId
                );

        ReflectionTestUtils.setField(
                service,
                "id",
                serviceId
        );

        SkillQualificationRule rule =
                SkillQualificationRule.create(
                        serviceId,
                        ServiceQualificationRuleType.ALL
                );

        when(categoryRepository.findActiveById(categoryId))
                .thenReturn(Optional.of(category));

        when(serviceRepository.findByCategoryIdAndActiveTrue(categoryId))
                .thenReturn(List.of(service));

        when(requirementRepository.findActiveByServiceItemIds(
                List.of(serviceId)
        )).thenReturn(List.of());

        when(ruleRepository.findByServiceItemId(serviceId))
                .thenReturn(Optional.of(rule));

        CategoryResponse result =
                getCatalogService.getCategoryWithServices(categoryId);

        assertEquals(
                ServiceQualificationRuleType.ALL,
                result.services().get(0).qualificationRule()
        );
    }

    // =========================================================
    // GET SERVICE BY ID TESTS
    // =========================================================

    @Test
    void getServiceById_shouldReturnServiceWithQualification() {

        UUID serviceId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        UUID skillId = UUID.randomUUID();

        ServiceCategory category =
                ServiceCategory.create(
                        "Plumbing",
                        "Plumbing services"
                );

        ReflectionTestUtils.setField(
                category,
                "id",
                categoryId
        );

        ServiceItem service =
                ServiceItem.create(
                        "Pipe Repair",
                        "Repair pipes",
                        categoryId
                );

        ReflectionTestUtils.setField(
                service,
                "id",
                serviceId
        );

        CatalogSkill skill = CatalogSkill.create(
                categoryId,
                "Pipe Installation",
                "Installation of water pipes"
        );

        ReflectionTestUtils.setField(
                skill,
                "id",
                skillId
        );

        ServiceSkillRequirement requirement =
                ServiceSkillRequirement.create(
                        serviceId,
                        skillId
                );

        when(serviceRepository.findByIdAndActiveTrue(serviceId))
                .thenReturn(Optional.of(service));

        when(categoryRepository.findActiveById(categoryId))
                .thenReturn(Optional.of(category));

        when(requirementRepository.findActiveByServiceItemId(serviceId))
                .thenReturn(List.of(requirement));

        when(skillRepository.findAllActiveByIds(List.of(skillId)))
                .thenReturn(List.of(skill));

        when(ruleRepository.findByServiceItemId(serviceId))
                .thenReturn(Optional.empty());

        ServiceItemResponse response =
                getCatalogService.getServiceById(serviceId);

        assertEquals(serviceId, response.id());
        assertEquals("Pipe Repair", response.name());
        assertEquals("Plumbing", response.categoryName());

        assertEquals(
                ServiceQualificationRuleType.ANY,
                response.qualificationRule()
        );

        assertEquals(1, response.requiredSkills().size());
        assertEquals(skillId, response.requiredSkills().get(0).id());
    }

    @Test
    void getServiceById_shouldRejectInactiveOrMissingService() {

        UUID serviceId = UUID.randomUUID();

        when(serviceRepository.findByIdAndActiveTrue(serviceId))
                .thenReturn(Optional.empty());

        assertThrows(
                ServiceNotFoundException.class,
                () -> getCatalogService.getServiceById(serviceId)
        );

        verify(categoryRepository, never()).findActiveById(any());
        verify(requirementRepository, never())
                .findActiveByServiceItemId(any());
    }

    @Test
    void getServiceById_shouldRejectServiceWithInactiveCategory() {

        UUID serviceId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        ServiceItem service =
                ServiceItem.create(
                        "Pipe Repair",
                        "Repair pipes",
                        categoryId
                );

        ReflectionTestUtils.setField(
                service,
                "id",
                serviceId
        );

        when(serviceRepository.findByIdAndActiveTrue(serviceId))
                .thenReturn(Optional.of(service));

        when(categoryRepository.findActiveById(categoryId))
                .thenReturn(Optional.empty());

        assertThrows(
                CategoryNotFoundException.class,
                () -> getCatalogService.getServiceById(serviceId)
        );
    }
}
