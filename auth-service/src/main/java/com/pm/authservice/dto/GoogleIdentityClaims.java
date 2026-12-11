package com.pm.authservice.dto;

public record GoogleIdentityClaims(
        String subject,
        String email,
        String fullName
) {
}