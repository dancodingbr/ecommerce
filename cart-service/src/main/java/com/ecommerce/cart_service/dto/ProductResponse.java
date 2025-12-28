package com.ecommerce.cart_service.dto;

import java.math.BigDecimal;

public record ProductResponse(
        String id,
        String name,
        BigDecimal price
) {
}
