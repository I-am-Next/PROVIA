package com.pm.servicecatalog.presentation.controller;

import com.pm.contracts.catalog.SkillUpdatedEvent;
import com.pm.servicecatalog.application.dto.CatalogSkillResponse;
import com.pm.servicecatalog.application.event.DomainEventPublisher;
import com.pm.servicecatalog.domain.model.CatalogSkill;
import com.pm.servicecatalog.domain.ports.out.CatalogSkillRepository;
import com.pm.servicecatalog.shared.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/catalog/admin/skills")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSkillLifecycleController {

    private final CatalogSkillRepository skillRepository;
    private final DomainEventPublisher eventPublisher;

    public AdminSkillLifecycleController(
            CatalogSkillRepository skillRepository,
            DomainEventPublisher eventPublisher
    ) {
        this.skillRepository = skillRepository;
        this.eventPublisher = eventPublisher;
    }

    @DeleteMapping("/{skillId}")
    @Transactional
    public ApiResponse<CatalogSkillResponse> deactivateSkill(
            @PathVariable UUID skillId
    ) {
        CatalogSkill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Canonical skill not found"
                ));

        if (!skill.isActive()) {
            return ApiResponse.ok(toResponse(skill));
        }

        skill.deactivate();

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

        return ApiResponse.ok(toResponse(saved));
    }

    private CatalogSkillResponse toResponse(CatalogSkill skill) {
        return new CatalogSkillResponse(
                skill.getId(),
                skill.getCategoryId(),
                skill.getName(),
                skill.getDescription(),
                skill.isActive()
        );
    }
}