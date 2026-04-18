package com.ecommerce.product_service.controller;

import com.ecommerce.product_service.dto.ProductRequest;
import com.ecommerce.product_service.dto.ProductResponse;
import com.ecommerce.product_service.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminProductController.class)
@AutoConfigureMockMvc(addFilters = false)
class AdminProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProductService productService;

    private ProductRequest sampleRequest() {
        return new ProductRequest("Widget", "A nice widget", new BigDecimal("9.99"), 10, "SKU-001", "Gadgets");
    }

    private ProductResponse sampleResponse(String id) {
        return new ProductResponse(id, "Widget", "A nice widget", new BigDecimal("9.99"), 10, "SKU-001", "Gadgets", null);
    }

    // 1. POST /api/admin/products → 201
    @Test
    void createProduct_returns201() throws Exception {
        doNothing().when(productService).createProduct(any(ProductRequest.class));

        mockMvc.perform(post("/api/admin/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest())))
                .andExpect(status().isCreated());
    }

    // 2. PUT /api/admin/products/{id} → 200
    @Test
    void updateProduct_returns200() throws Exception {
        doNothing().when(productService).updateProduct(eq("123"), any(ProductRequest.class));

        mockMvc.perform(put("/api/admin/products/123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest())))
                .andExpect(status().isOk());
    }

    // 3. GET /api/admin/products → 200 with full product list
    @Test
    void getAllProducts_returns200() throws Exception {
        when(productService.getAllProducts())
                .thenReturn(List.of(sampleResponse("p1"), sampleResponse("p2")));

        mockMvc.perform(get("/api/admin/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("p1"))
                .andExpect(jsonPath("$[1].id").value("p2"));
    }

    // 4. DELETE /api/admin/products/{id} → 200
    @Test
    void deleteProduct_returns200() throws Exception {
        doNothing().when(productService).deleteProduct("123");

        mockMvc.perform(delete("/api/admin/products/123"))
                .andExpect(status().isOk());
    }

    // 5. GET /api/admin/products/{id} → 200 with product body
    @Test
    void getProductById_admin_returns200() throws Exception {
        when(productService.getProductById("123")).thenReturn(sampleResponse("123"));

        mockMvc.perform(get("/api/admin/products/123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("123"))
                .andExpect(jsonPath("$.name").value("Widget"));
    }

    // 6. Validation: blank name → 400 ProblemDetail with field errors
    @Test
    void createProduct_withBlankName_returnsProblemDetail() throws Exception {
        ProductRequest invalid = new ProductRequest("", "A widget", new BigDecimal("9.99"), 10, "SKU-001", "Gadgets");

        mockMvc.perform(post("/api/admin/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_PROBLEM_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors[0].field").exists())
                .andExpect(jsonPath("$.errors[0].message").exists());
    }

    @Test
    void createProduct_withNullPrice_returns400() throws Exception {
        ProductRequest invalid = new ProductRequest("Widget", "A widget", null, 10, "SKU-001", "Gadgets");

        mockMvc.perform(post("/api/admin/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createProduct_withZeroPrice_returns400() throws Exception {
        ProductRequest invalid = new ProductRequest("Widget", "A widget", BigDecimal.ZERO, 10, "SKU-001", "Gadgets");

        mockMvc.perform(post("/api/admin/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createProduct_withNegativeStock_returns400() throws Exception {
        ProductRequest invalid = new ProductRequest("Widget", "A widget", new BigDecimal("9.99"), -1, "SKU-001", "Gadgets");

        mockMvc.perform(post("/api/admin/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateProduct_withBlankSkuCode_returns400() throws Exception {
        ProductRequest invalid = new ProductRequest("Widget", "A widget", new BigDecimal("9.99"), 10, "", "Gadgets");

        mockMvc.perform(put("/api/admin/products/123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateProduct_withBlankCategory_returns400() throws Exception {
        ProductRequest invalid = new ProductRequest("Widget", "A widget", new BigDecimal("9.99"), 10, "SKU-001", "");

        mockMvc.perform(put("/api/admin/products/123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }
}
