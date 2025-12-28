package com.ecommerce.api_gateway.dto;

public record AddToCartInput(
        String userId,
        String productId,
        int quantity
) {
}
