package com.pm.userservice.application.service;

import com.pm.userservice.api.dto.*;

import java.util.List;

public interface UserProfileService {

    UserProfileResponse getMyProfile(String authUserId);

    UserProfileResponse updateMyProfile(
            String authUserId,
            UserProfileUpdateRequest request
    );

    UserProfileResponse updateMyLocation(
            String authUserId,
            UserLocationUpdateRequest request
    );

    List<CustomerSummaryResponse> getCustomerSummaries(
            CustomerSummaryBatchRequest request
    );

    List<AdminUserProfileResponse> getAdminUserProfiles(
            CustomerSummaryBatchRequest request
    );
}