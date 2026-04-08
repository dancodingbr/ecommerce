package com.ecommerce.api_gateway.dto;

public record OrderLineItemResponse(
        String productId,
        Double price,
        Integer quantity
) {
}
