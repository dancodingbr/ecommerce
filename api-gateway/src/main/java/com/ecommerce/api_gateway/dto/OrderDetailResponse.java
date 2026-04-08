package com.ecommerce.api_gateway.dto;

import java.util.List;

public record OrderDetailResponse(
        Long orderId,
        String orderReference,
        String orderDate,
        String status,
        Double total,
        List<OrderLineItemResponse> items
) {
}
