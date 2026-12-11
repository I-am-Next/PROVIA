package com.pm.authservice.controller;

import com.pm.authservice.dto.request.AdminRoleProvisioningRequest;
import com.pm.authservice.dto.response.AdminRoleProvisioningResponse;
import com.pm.authservice.dto.response.ApiResponse;
import com.pm.authservice.service.AdminRoleProvisioningService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/internal/v1/admin-accounts")
@PreAuthorize("hasRole('INTERNAL_SERVICE')")
public class AdminRoleProvisioningController {

    private final AdminRoleProvisioningService provisioningService;

    public AdminRoleProvisioningController(
            AdminRoleProvisioningService provisioningService
    ) {
        this.provisioningService = provisioningService;
    }

    @PostMapping("/grant")
    public ResponseEntity<ApiResponse<AdminRoleProvisioningResponse>> grant(
            @Valid @RequestBody AdminRoleProvisioningRequest request
    ) {
        AdminRoleProvisioningResponse response =
                provisioningService.grantAdminRole(request.email());

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    @PostMapping("/revoke")
    public ResponseEntity<ApiResponse<AdminRoleProvisioningResponse>> revoke(
            @Valid @RequestBody AdminRoleProvisioningRequest request
    ) {
        AdminRoleProvisioningResponse response =
                provisioningService.revokeAdminRole(request.email());

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}
