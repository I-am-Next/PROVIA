package com.pm.authservice.dto.request;

import com.pm.authservice.model.Role;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record AdminUserSearchRequest(
        @Size(max = 150)
        String search,

        Role role,

        Boolean enabled,

        Boolean emailVerified,

        @Min(0)
        Integer page,

        @Min(1)
        @Max(100)
        Integer size
) {
    public int resolvedPage() {
        return page == null ? 0 : page;
    }

    public int resolvedSize() {
        return size == null ? 20 : size;
    }
}