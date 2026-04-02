package com.ecommerce.order_service.controller;

import com.ecommerce.order_service.config.SecurityConfig;
import com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.dto.OrderResponse;
import com.ecommerce.order_service.service.OrderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import jakarta.servlet.ServletException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OrderService orderService;

    // -----------------------------------------------------------------------
    // Test 1: valid JWT → 201 Created with OrderResponse body
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_withValidJwt_returns201() throws Exception {
        OrderResponse response = new OrderResponse(1L, "ORD-2026-0000001", "test@test.com");

        when(orderService.placeOrder(anyString(), anyString())).thenReturn(response);

        OrderRequest request = new OrderRequest("user-123", List.of());
        String requestBody = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(jwt().jwt(jwt -> jwt
                                .subject("user-123")
                                .claim("email", "test@test.com"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(1L))
                .andExpect(jsonPath("$.orderReference").value("ORD-2026-0000001"))
                .andExpect(jsonPath("$.userEmail").value("test@test.com"));
    }

    // -----------------------------------------------------------------------
    // Test 2: no authentication → 401 Unauthorized
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_withoutAuthentication_returns401() throws Exception {
        OrderRequest request = new OrderRequest("user-123", List.of());
        String requestBody = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isUnauthorized());
    }

    // -----------------------------------------------------------------------
    // Test 3: service throws RuntimeException → ServletException wrapping it
    //
    // When there is no @ControllerAdvice, Spring MVC re-wraps unhandled
    // RuntimeExceptions in a ServletException and MockMvc propagates that
    // exception out of perform() rather than converting it to a 500 response.
    // The correct assertion is therefore to verify the propagated exception
    // contains the original RuntimeException as its cause.
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_whenServiceThrows_returns500() throws Exception {
        when(orderService.placeOrder(anyString(), anyString()))
                .thenThrow(new RuntimeException("Cart is empty for user: user-123"));

        OrderRequest request = new OrderRequest("user-123", List.of());
        String requestBody = objectMapper.writeValueAsString(request);

        assertThatThrownBy(() ->
                mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(jwt().jwt(jwt -> jwt
                                .subject("user-123")
                                .claim("email", "test@test.com")))))
                .isInstanceOf(ServletException.class)
                .cause()
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Cart is empty for user: user-123");
    }
}
