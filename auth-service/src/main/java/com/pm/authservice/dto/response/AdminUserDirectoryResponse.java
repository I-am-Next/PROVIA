package com.pm.authservice.dto.response;

import java.util.List;

public record AdminUserDirectoryResponse(
        List<AdminUserIdentityResponse> content,
        long totalElements,
        int totalPages,
        int page,
        int size
) {
}