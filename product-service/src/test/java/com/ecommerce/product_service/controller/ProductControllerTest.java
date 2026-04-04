package com.ecommerce.product_service.controller;

import com.ecommerce.product_service.dto.ProductResponse;
import com.ecommerce.product_service.exception.ProductNotFoundException;
import com.ecommerce.product_service.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    private ProductResponse sampleResponse(String id) {
        return new ProductResponse(id, "Widget", "A nice widget", new BigDecimal("9.99"), 10, "SKU-001", "Gadgets", null);
    }

    // 1. GET /api/products/{id} → 200 with JSON body
    @Test
    void getProductById_exists_returns200() throws Exception {
        when(productService.getProductById("123")).thenReturn(sampleResponse("123"));

        mockMvc.perform(get("/api/products/123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("123"))
                .andExpect(jsonPath("$.name").value("Widget"))
                .andExpect(jsonPath("$.price").value(9.99));
    }

    // 2. GET /api/products/{id} → 404 when service throws ProductNotFoundException
    @Test
    void getProductById_notFound_returns404() throws Exception {
        when(productService.getProductById("999")).thenThrow(new ProductNotFoundException("999"));

        mockMvc.perform(get("/api/products/999"))
                .andExpect(status().isNotFound());
    }

    // 3. GET /api/products → 200 with array of 2 products
    @Test
    void getAllAvailableProducts_returns200() throws Exception {
        when(productService.getAllAvailableProducts())
                .thenReturn(List.of(sampleResponse("p1"), sampleResponse("p2")));

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("p1"))
                .andExpect(jsonPath("$[1].id").value("p2"));
    }

    // 4. GET /api/products/batch?ids=1,2 → 200 with matching products
    @Test
    void getProductsByIds_returns200() throws Exception {
        when(productService.findAllByIds(List.of("1", "2")))
                .thenReturn(List.of(sampleResponse("1"), sampleResponse("2")));

        mockMvc.perform(get("/api/products/batch").param("ids", "1", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("1"))
                .andExpect(jsonPath("$[1].id").value("2"));
    }
}
