package com.ecommerce.product_service.controller;

import com.ecommerce.product_service.dto.ProductResponse;
import com.ecommerce.product_service.exception.ProductNotFoundException;
import com.ecommerce.product_service.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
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

    // 2. GET /api/products/{id} → 404 ProblemDetail when service throws ProductNotFoundException
    @Test
    void getProductById_notFound_returns404ProblemDetail() throws Exception {
        when(productService.getProductById("999")).thenThrow(new ProductNotFoundException("999"));

        mockMvc.perform(get("/api/products/999")
                        .accept(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Product with ID 999 not found"));
    }

    // 3. GET /api/products/{id} → 500 ProblemDetail with safe message on unexpected exception
    @Test
    void getProductById_unexpectedException_returns500ProblemDetail() throws Exception {
        when(productService.getProductById("boom")).thenThrow(new RuntimeException("DB connection lost"));

        mockMvc.perform(get("/api/products/boom")
                        .accept(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.title").value("Internal Server Error"))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred. Please try again later."));
    }

    // 4. GET /api/products → 200 with array of 2 products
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

    // 5. GET /api/products/batch?ids=1,2 → 200 with matching products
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
