package com.ecommerce.api_gateway.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record AddToCartInput(
        @NotBlank String userId,
        @NotBlank String productId,
        @Min(1) int quantity
) {
}
