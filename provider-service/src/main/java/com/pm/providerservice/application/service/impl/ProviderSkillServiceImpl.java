package com.pm.providerservice.application.service.impl;

import com.pm.contracts.provider.ProviderSkillProposedEvent;
import com.pm.providerservice.api.dto.request.CreateProviderSkillRequest;
import com.pm.providerservice.application.ports.OutboxDomainEventPublisher;
import com.pm.providerservice.application.service.ProviderSkillService;
import com.pm.providerservice.domain.ProviderProfile;
import com.pm.providerservice.domain.ProviderSkill;
import com.pm.providerservice.exception.ProviderProfileNotFoundException;
import com.pm.providerservice.repository.ProviderProfileRepository;
import com.pm.providerservice.repository.ProviderSkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ProviderSkillServiceImpl implements ProviderSkillService {

    private final ProviderSkillRepository skillRepository;
    private final ProviderProfileRepository profileRepository;
    private final OutboxDomainEventPublisher outboxEventPublisher;

    public ProviderSkillServiceImpl(
            ProviderSkillRepository skillRepository,
            ProviderProfileRepository profileRepository,
            OutboxDomainEventPublisher outboxEventPublisher
    ) {
        this.skillRepository = skillRepository;
        this.profileRepository = profileRepository;
        this.outboxEventPublisher = outboxEventPublisher;
    }

    @Override
    public ProviderSkill createSkill(
            Jwt jwt,
            CreateProviderSkillRequest request
    ) {
        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Skill registration request is required"
            );
        }

        validateRequest(request);

        ProviderProfile profile = getMyProfile(jwt);

        ProviderSkill skill;

        if (request.isCanonicalSkill()) {
            boolean alreadyRegistered =
                    skillRepository.existsByProviderProfile_IdAndSkillId(
                            profile.getId(),
                            request.skillId()
                    );

            if (alreadyRegistered) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "You have already registered this skill"
                );
            }

            skill = ProviderSkill.registered(
                    profile,
                    request.categoryId(),
                    request.skillId(),
                    request.description()
            );

            return skillRepository.save(skill);
        }

        skill = ProviderSkill.proposed(
                profile,
                request.categoryId(),
                request.proposedSkillName(),
                request.description()
        );

        /*
         * Save first so the generated ProviderSkill ID can also be used
         * as the proposal ID in the catalogue review workflow.
         *
         * The entity and outbox event are committed in the same transaction.
         */
        skill = skillRepository.saveAndFlush(skill);

        ProviderSkillProposedEvent event =
                new ProviderSkillProposedEvent(
                        UUID.randomUUID(),
                        1,
                        Instant.now(),
                        skill.getId(),
                        profile.getId(),
                        skill.getCategoryId(),
                        skill.getProposedSkillName(),
                        skill.getDescription()
                );

        outboxEventPublisher.publish(event);

        return skill;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProviderSkill> getMySkills(Jwt jwt) {
        ProviderProfile profile = getMyProfile(jwt);

        return skillRepository
                .findAllByProviderProfile_IdOrderByCreatedAtDesc(
                        profile.getId()
                );
    }

    private void validateRequest(CreateProviderSkillRequest request) {
        if (request.categoryId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Skill category is required"
            );
        }

        boolean canonical = request.isCanonicalSkill();
        boolean proposed = request.isProposedSkill();

        if (canonical == proposed) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide exactly one of skillId or proposedSkillName"
            );
        }

        if (proposed && request.proposedSkillName().trim().length() > 150) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Proposed skill name cannot exceed 150 characters"
            );
        }
    }

    private ProviderProfile getMyProfile(Jwt jwt) {
        if (jwt == null
                || jwt.getSubject() == null
                || jwt.getSubject().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated user is required"
            );
        }

        return profileRepository
                .findByAuthUserId(jwt.getSubject())
                .orElseThrow(ProviderProfileNotFoundException::new);
    }
}