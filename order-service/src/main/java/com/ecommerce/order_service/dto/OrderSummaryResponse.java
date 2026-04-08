package com.ecommerce.order_service.dto;

public record OrderSummaryResponse(
        Long orderId,
        String orderReference,
        String orderDate,
        String status
) {
}
