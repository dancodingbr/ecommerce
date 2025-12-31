package com.ecommerce.product_service.controller;

import com.ecommerce.product_service.dto.ProductResponse;
import com.ecommerce.product_service.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ProductResponse getProductById(@PathVariable String id) {
        return productService.getProductById(id);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<ProductResponse> getAllAvailableProducts() {
        // The public endpoint only shows what is actually in stock
        return productService.getAllAvailableProducts();
    }

    @GetMapping("/batch")
    public List<ProductResponse> getProductsByIds(@RequestParam List<String> ids) {
        return productService.findAllByIds(ids);
    }
}
