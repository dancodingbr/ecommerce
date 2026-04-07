package com.ecommerce.api_gateway.dto;

public record UserProfileResponse(
        String id,
        String username,
        String email,
        String firstName,
        String lastName,
        String memberSince
) {
}
