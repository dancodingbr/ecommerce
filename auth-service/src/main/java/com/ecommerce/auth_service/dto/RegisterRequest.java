package com.ecommerce.auth_service.dto;

public record RegisterRequest(
        String username,
        String password,
        String email,
        String firstName,
        String lastName
) {
}
