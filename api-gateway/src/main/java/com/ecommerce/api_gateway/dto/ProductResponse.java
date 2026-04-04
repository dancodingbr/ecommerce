package com.ecommerce.api_gateway.dto;

public record ProductResponse(
        String id,
        String name,
        String description,
        Double price,
        Integer stockQuantity,
        String category,
        String imageUrl
) {
}
