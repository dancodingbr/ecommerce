package com.ecommerce.order_service.dto;

import java.math.BigDecimal;

public record CartItemResponse(
        String productId,
        String productName,
        int quantity,
        BigDecimal price
) {
}
