package com.ecommerce.api_gateway.dto;

import jakarta.validation.constraints.NotBlank;

public record CheckoutInput(@NotBlank String userId, @NotBlank String idempotencyKey) {
}
