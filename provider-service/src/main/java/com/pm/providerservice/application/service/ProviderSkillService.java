package com.pm.providerservice.application.service;

import com.pm.providerservice.api.dto.request.CreateProviderSkillRequest;
import com.pm.providerservice.domain.ProviderSkill;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

public interface ProviderSkillService {

    ProviderSkill createSkill(
            Jwt jwt,
            CreateProviderSkillRequest request
    );

    List<ProviderSkill> getMySkills(Jwt jwt);
}