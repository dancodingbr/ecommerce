package com.ecommerce.api_gateway.dto;

public record OrderResponse(
        Long orderId,
        String orderReference,
        String userEmail
) {
}
