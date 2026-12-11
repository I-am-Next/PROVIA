package com.pm.providerservice.controller;

import com.pm.providerservice.api.dto.request.CreateProviderSkillRequest;
import com.pm.providerservice.api.dto.response.ProviderSkillResponse;
import com.pm.providerservice.application.mapper.ProviderSkillMapper;
import com.pm.providerservice.application.service.ProviderSkillService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/providers/profile/skills")
public class ProviderSkillController {

    private final ProviderSkillService providerSkillService;
    private final ProviderSkillMapper providerSkillMapper;

    public ProviderSkillController(
            ProviderSkillService providerSkillService,
            ProviderSkillMapper providerSkillMapper
    ) {
        this.providerSkillService = providerSkillService;
        this.providerSkillMapper = providerSkillMapper;
    }

    @PostMapping
    public ResponseEntity<ProviderSkillResponse> registerSkill(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateProviderSkillRequest request
    ) {
        var skill = providerSkillService.createSkill(jwt, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(providerSkillMapper.toResponse(skill));
    }

    @GetMapping
    public ResponseEntity<List<ProviderSkillResponse>> getMySkills(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(
                providerSkillMapper.toResponses(
                        providerSkillService.getMySkills(jwt)
                )
        );
    }
}