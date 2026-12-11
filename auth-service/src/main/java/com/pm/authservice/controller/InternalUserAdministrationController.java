package com.pm.authservice.controller;

import com.pm.authservice.dto.request.AdminUserSearchRequest;
import com.pm.authservice.dto.response.AdminUserDirectoryResponse;
import com.pm.authservice.dto.response.AdminUserIdentityResponse;
import com.pm.authservice.dto.response.ApiResponse;
import com.pm.authservice.service.AdminUserAdministrationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/internal/v1/admin-accounts")
@PreAuthorize("hasRole('INTERNAL_SERVICE')")
public class InternalUserAdministrationController {

    private final AdminUserAdministrationService administrationService;

    public InternalUserAdministrationController(
            AdminUserAdministrationService administrationService
    ) {
        this.administrationService = administrationService;
    }

    /**
     * Search and paginate Auth user accounts.
     */
    @GetMapping("/directory")
    public ResponseEntity<ApiResponse<AdminUserDirectoryResponse>> search(
            @Valid @ModelAttribute AdminUserSearchRequest request
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        administrationService.searchUsers(request)
                )
        );
    }

    /**
     * Retrieve an individual user's Auth identity details.
     */
    @GetMapping("/directory/{userId}")
    public ResponseEntity<ApiResponse<AdminUserIdentityResponse>> findById(
            @PathVariable UUID userId
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        administrationService.findById(userId)
                )
        );
    }

    /**
     * Suspend a user account and invalidate its active sessions.
     */
    @PatchMapping("/{userId}/suspend")
    public ResponseEntity<ApiResponse<AdminUserIdentityResponse>> suspend(
            @PathVariable UUID userId
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        administrationService.suspend(userId)
                )
        );
    }

    /**
     * Reactivate a previously suspended user account.
     */
    @PatchMapping("/{userId}/reactivate")
    public ResponseEntity<ApiResponse<AdminUserIdentityResponse>> reactivate(
            @PathVariable UUID userId
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        administrationService.reactivate(userId)
                )
        );
    }
}
