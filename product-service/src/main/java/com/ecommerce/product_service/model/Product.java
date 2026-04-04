package com.ecommerce.product_service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;

@Document(value = "products") // Defines the collection name in MongoDB
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class Product {
    @Id
    private String id; // MongoDB IDs are Strings (UUIDs or ObjectIds)
    private String name;
    private String description;
    private BigDecimal price;
    private Integer stockQuantity;
    private String skuCode; // Stock Keeping Unit: unique alphanumeric code used to inventory tracking
    private String category;
    private String imageUrl;
}
