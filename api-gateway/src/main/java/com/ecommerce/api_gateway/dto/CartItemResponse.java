package com.ecommerce.api_gateway.dto;

import java.math.BigDecimal;

public record CartItemResponse(
        String productId,
        String productName,
        int quantity,
        BigDecimal price
) {
}
