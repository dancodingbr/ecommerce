package com.ecommerce.api_gateway.dto;

public record Product(
        String id,
        String name,
        String description,
        Double price,
        Integer stockQuantity,
        String category
) {
}
