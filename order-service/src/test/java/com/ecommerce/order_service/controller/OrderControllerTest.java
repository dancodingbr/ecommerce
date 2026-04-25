package com.ecommerce.order_service.controller;

import com.ecommerce.order_service.config.SecurityConfig;
import com.ecommerce.order_service.dto.OrderDetailResponse;
import com.ecommerce.order_service.dto.OrderItemDetailResponse;
import com.ecommerce.order_service.dto.OrderItemRequest;
import com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.dto.OrderResponse;
import com.ecommerce.order_service.dto.OrderSummaryResponse;
import com.ecommerce.order_service.exception.OrderAccessDeniedException;
import com.ecommerce.order_service.exception.OrderNotFoundException;
import com.ecommerce.order_service.service.OrderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

        when(orderService.placeOrder(anyString(), anyString(), anyString())).thenReturn(response);

        OrderItemRequest item = new OrderItemRequest("prod-1", 2, new BigDecimal("9.99"));
        OrderRequest request = new OrderRequest("user-123", List.of(item), "idem-key-abc");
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
    // Test: duplicate idempotency key → 201 with same existing order response
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_withDuplicateIdempotencyKey_returns201WithExistingOrder() throws Exception {
        OrderResponse existingResponse = new OrderResponse(7L, "ORD-2026-0000007", "test@test.com");

        when(orderService.placeOrder(anyString(), anyString(), eq("idem-key-dup"))).thenReturn(existingResponse);

        OrderItemRequest item = new OrderItemRequest("prod-1", 1, new BigDecimal("9.99"));
        OrderRequest request = new OrderRequest("user-123", List.of(item), "idem-key-dup");

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(jwt().jwt(jwt -> jwt
                                .subject("user-123")
                                .claim("email", "test@test.com"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(7L))
                .andExpect(jsonPath("$.orderReference").value("ORD-2026-0000007"));
    }

    // -----------------------------------------------------------------------
    // Test 2: no authentication → 401 Unauthorized
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_withoutAuthentication_returns401() throws Exception {
        OrderItemRequest item = new OrderItemRequest("prod-1", 2, new BigDecimal("9.99"));
        OrderRequest request = new OrderRequest("user-123", List.of(item), "idem-key-abc");
        String requestBody = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isUnauthorized());
    }

    // -----------------------------------------------------------------------
    // Test: GET /api/orders/my with valid JWT → 200 with order list
    // -----------------------------------------------------------------------
    @Test
    void getMyOrders_withValidJwt_returns200WithList() throws Exception {
        OrderSummaryResponse summary = new OrderSummaryResponse(
                1L, "ORD-2026-0000001", "2026-03-12T10:00:00", "DELIVERED");

        when(orderService.getOrdersByUserId("user-123")).thenReturn(List.of(summary));

        mockMvc.perform(get("/api/orders/my")
                        .with(jwt().jwt(jwt -> jwt.subject("user-123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderId").value(1L))
                .andExpect(jsonPath("$[0].orderReference").value("ORD-2026-0000001"))
                .andExpect(jsonPath("$[0].status").value("DELIVERED"));
    }

    // -----------------------------------------------------------------------
    // Test: GET /api/orders/my without JWT → 401
    // -----------------------------------------------------------------------
    @Test
    void getMyOrders_withoutAuthentication_returns401() throws Exception {
        mockMvc.perform(get("/api/orders/my"))
                .andExpect(status().isUnauthorized());
    }

    // -----------------------------------------------------------------------
    // Test: GET /api/orders/my when user has no orders → 200 with empty list
    // -----------------------------------------------------------------------
    @Test
    void getMyOrders_noOrders_returns200WithEmptyList() throws Exception {
        when(orderService.getOrdersByUserId("user-empty")).thenReturn(List.of());

        mockMvc.perform(get("/api/orders/my")
                        .with(jwt().jwt(jwt -> jwt.subject("user-empty"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    // -----------------------------------------------------------------------
    // Validation: null userId → 400 ProblemDetail with field errors
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_withNullUserId_returnsProblemDetail() throws Exception {
        // Provide valid idempotencyKey so only userId fails validation
        OrderItemRequest item = new OrderItemRequest("prod-1", 2, new BigDecimal("9.99"));
        OrderRequest request = new OrderRequest(null, List.of(item), "idem-key-valid");

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_PROBLEM_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(jwt().jwt(jwt -> jwt
                                .subject("user-123")
                                .claim("email", "test@test.com"))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.errors[0].field").value("userId"))
                .andExpect(jsonPath("$.errors[0].message").value("Customer id is required"));
    }

    // -----------------------------------------------------------------------
    // Validation: blank idempotencyKey → 400 ProblemDetail
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_withBlankIdempotencyKey_returnsProblemDetail() throws Exception {
        OrderItemRequest item = new OrderItemRequest("prod-1", 2, new BigDecimal("9.99"));
        OrderRequest request = new OrderRequest("user-123", List.of(item), "");

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_PROBLEM_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(jwt().jwt(jwt -> jwt
                                .subject("user-123")
                                .claim("email", "test@test.com"))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.errors[0].field").value("idempotencyKey"))
                .andExpect(jsonPath("$.errors[0].message").value("Idempotency key is required"));
    }

    // -----------------------------------------------------------------------
    // Service throws RuntimeException → 500 ProblemDetail with safe message
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_whenServiceThrows_returns500() throws Exception {
        when(orderService.placeOrder(anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("Cart is empty for user: user-123"));

        OrderItemRequest item = new OrderItemRequest("prod-1", 2, new BigDecimal("9.99"));
        OrderRequest request = new OrderRequest("user-123", List.of(item), "idem-key-abc");

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_PROBLEM_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(jwt().jwt(jwt -> jwt
                                .subject("user-123")
                                .claim("email", "test@test.com"))))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.title").value("Internal Server Error"))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred. Please try again later."));
    }

    // -----------------------------------------------------------------------
    // Test: GET /api/orders/{orderId} with valid JWT → 200 with OrderDetailResponse
    // -----------------------------------------------------------------------
    @Test
    void getOrderDetail_withValidJwt_returns200() throws Exception {
        OrderItemDetailResponse item = new OrderItemDetailResponse("prod-1", "Widget", null, new BigDecimal("9.99"), 2);
        OrderDetailResponse detail = new OrderDetailResponse(
                1L, "ORD-2026-0000001", "2026-04-07T10:00:00", "DELIVERED",
                new BigDecimal("19.98"), List.of(item));

        when(orderService.getOrderDetail(1L, "user-123")).thenReturn(detail);

        mockMvc.perform(get("/api/orders/1")
                        .with(jwt().jwt(jwt -> jwt.subject("user-123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(1L))
                .andExpect(jsonPath("$.orderReference").value("ORD-2026-0000001"))
                .andExpect(jsonPath("$.items[0].productId").value("prod-1"))
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    // -----------------------------------------------------------------------
    // Test: GET /api/orders/{orderId} without JWT → 401
    // -----------------------------------------------------------------------
    @Test
    void getOrderDetail_withoutAuthentication_returns401() throws Exception {
        mockMvc.perform(get("/api/orders/1"))
                .andExpect(status().isUnauthorized());
    }

    // -----------------------------------------------------------------------
    // Test: GET /api/orders/{orderId} when order not found → 404 ProblemDetail
    // -----------------------------------------------------------------------
    @Test
    void getOrderDetail_notFound_returns404ProblemDetail() throws Exception {
        when(orderService.getOrderDetail(eq(999L), anyString()))
                .thenThrow(new OrderNotFoundException(999L));

        mockMvc.perform(get("/api/orders/999")
                        .accept(MediaType.APPLICATION_PROBLEM_JSON)
                        .with(jwt().jwt(jwt -> jwt.subject("user-123"))))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Order not found: 999"));
    }

    // -----------------------------------------------------------------------
    // Test: GET /api/orders/{orderId} by wrong user → 403 ProblemDetail
    // -----------------------------------------------------------------------
    @Test
    void getOrderDetail_wrongUser_returns403ProblemDetail() throws Exception {
        when(orderService.getOrderDetail(eq(1L), anyString()))
                .thenThrow(new OrderAccessDeniedException(1L));

        mockMvc.perform(get("/api/orders/1")
                        .accept(MediaType.APPLICATION_PROBLEM_JSON)
                        .with(jwt().jwt(jwt -> jwt.subject("user-123"))))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.title").value("Forbidden"))
                .andExpect(jsonPath("$.detail").value("Access denied for order: 1"));
    }
}
