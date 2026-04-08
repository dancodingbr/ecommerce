package com.ecommerce.api_gateway.dto;

public record OrderLineItemResponse(
        String productId,
        String productName,
        String imageUrl,
        Double price,
        Integer quantity
) {
}
