package com.pm.userservice.application.service.impl;

import com.pm.userservice.api.dto.*;
import com.pm.userservice.application.service.UserProfileService;
import com.pm.userservice.domain.UserProfile;
import com.pm.userservice.exception.UserProfileNotFoundException;
import com.pm.userservice.infrastructure.persistence.UserProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class UserProfileServiceImpl implements UserProfileService {

    private final UserProfileRepository repository;

    public UserProfileServiceImpl(UserProfileRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getMyProfile(String authUserId) {

        UserProfile profile = repository.findByAuthUserId(authUserId)
                .orElseThrow(UserProfileNotFoundException::new);

        return UserProfileResponse.from(profile);
    }

    @Override
    public UserProfileResponse updateMyProfile(
            String authUserId,
            UserProfileUpdateRequest request
    ) {

        UserProfile profile = repository.findByAuthUserId(authUserId)
                .orElseThrow(UserProfileNotFoundException::new);

        profile.updateProfile(
                request.firstName(),
                request.lastName(),
                request.phone()
        );

        return UserProfileResponse.from(profile);
    }

    @Override
    public UserProfileResponse updateMyLocation(
            String authUserId,
            UserLocationUpdateRequest request
    ) {

        UserProfile profile = repository.findByAuthUserId(authUserId)
                .orElseThrow(UserProfileNotFoundException::new);

        profile.updatePreferredLocation(
                request.country(),
                request.state(),
                request.city(),
                request.area(),
                request.latitude(),
                request.longitude()
        );

        return UserProfileResponse.from(profile);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerSummaryResponse> getCustomerSummaries(
            CustomerSummaryBatchRequest request
    ) {

        List<String> authUserIds = request.userIds()
                .stream()
                .distinct()
                .map(Object::toString)
                .toList();

        return repository.findByAuthUserIdIn(authUserIds)
                .stream()
                .map(CustomerSummaryResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminUserProfileResponse> getAdminUserProfiles(
            CustomerSummaryBatchRequest request
    ) {
        List<String> authUserIds = request.userIds()
                .stream()
                .distinct()
                .map(UUID::toString)
                .toList();

        return repository.findByAuthUserIdIn(authUserIds)
                .stream()
                .map(AdminUserProfileResponse::from)
                .toList();
    }


}