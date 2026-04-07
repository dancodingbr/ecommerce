package com.ecommerce.api_gateway.dto;

public record OrderSummaryResponse(
        Long orderId,
        String orderReference,
        String orderDate,
        String status
) {
}
