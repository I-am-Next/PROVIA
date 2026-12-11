package com.pm.userservice.controller;

import com.pm.userservice.api.dto.AdminUserProfileResponse;
import com.pm.userservice.api.dto.CustomerSummaryBatchRequest;
import com.pm.userservice.api.dto.CustomerSummaryResponse;
import com.pm.userservice.application.service.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/internal/users")
public class InternalCustomerController {

    private final UserProfileService userProfileService;

    public InternalCustomerController(
            UserProfileService userProfileService
    ) {
        this.userProfileService = userProfileService;
    }

    @PostMapping("/customer-summaries")
    public ResponseEntity<List<CustomerSummaryResponse>> getCustomerSummaries(
            @Valid @RequestBody CustomerSummaryBatchRequest request
    ) {

        return ResponseEntity.ok(
                userProfileService.getCustomerSummaries(request)
        );
    }

    @PostMapping("/admin-profiles")
    public ResponseEntity<List<AdminUserProfileResponse>> getAdminUserProfiles(
            @Valid @RequestBody CustomerSummaryBatchRequest request
    ) {
        return ResponseEntity.ok(
                userProfileService.getAdminUserProfiles(request)
        );
    }

}