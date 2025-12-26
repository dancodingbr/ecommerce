package com.ecommerce.product_service.repository;

import com.ecommerce.product_service.model.Product;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends MongoRepository<Product, String> {
    // Spring Data MongoDB will automatically generate the logic for "Greater Than"
    List<Product> findByStockQuantityGreaterThan(Integer minStock);
}
