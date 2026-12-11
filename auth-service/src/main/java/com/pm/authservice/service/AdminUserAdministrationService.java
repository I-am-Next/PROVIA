package com.pm.authservice.service;

import com.pm.authservice.dto.request.AdminUserSearchRequest;
import com.pm.authservice.dto.response.AdminUserDirectoryResponse;
import com.pm.authservice.dto.response.AdminUserIdentityResponse;

import java.util.UUID;

public interface AdminUserAdministrationService {

    AdminUserDirectoryResponse searchUsers(
            AdminUserSearchRequest request
    );

    boolean userExists(UUID userId);

    AdminUserIdentityResponse findById(UUID userId);

    AdminUserIdentityResponse suspend(UUID userId);

    AdminUserIdentityResponse reactivate(UUID userId);
}