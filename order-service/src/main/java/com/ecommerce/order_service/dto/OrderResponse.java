package com.ecommerce.order_service.dto;

public record OrderResponse(
        Long orderId,
        String orderReference,
        String userEmail
) {
}
