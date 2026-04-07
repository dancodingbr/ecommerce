package com.ecommerce.auth_service.dto;

public record UserProfileResponse(
        String id,
        String username,
        String email,
        String firstName,
        String lastName,
        String memberSince
) {
}
