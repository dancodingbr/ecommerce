package com.ecommerce.cart_service.controller;

import com.ecommerce.cart_service.dto.CartItemRequest;
import com.ecommerce.cart_service.model.Cart;
import com.ecommerce.cart_service.model.CartItem;
import com.ecommerce.cart_service.service.CartService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CartController.class)
@AutoConfigureMockMvc(addFilters = false)
class CartControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CartService cartService;

    // -------------------------------------------------------------------------
    // GET /api/cart/{userId}
    // -------------------------------------------------------------------------

    @Test
    void getCart_returns200() throws Exception {
        Cart cart = new Cart("user-1");
        cart.getItems().add(new CartItem("prod-1", 2));

        when(cartService.getCart("user-1")).thenReturn(cart);

        mockMvc.perform(get("/api/cart/user-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("user-1"))
                .andExpect(jsonPath("$.items[0].productId").value("prod-1"))
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    // -------------------------------------------------------------------------
    // POST /api/cart/{userId}/items
    // -------------------------------------------------------------------------

    @Test
    void addToCart_returns201() throws Exception {
        CartItemRequest request = new CartItemRequest("prod-1", 3);

        Cart cart = new Cart("user-1");
        cart.getItems().add(new CartItem("prod-1", 3));

        when(cartService.addToCart("user-1", "prod-1", 3)).thenReturn(cart);

        mockMvc.perform(post("/api/cart/user-1/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].productId").value("prod-1"))
                .andExpect(jsonPath("$.items[0].quantity").value(3));
    }

    // -------------------------------------------------------------------------
    // POST /api/cart/{userId}/items — validation → 400 ProblemDetail
    // -------------------------------------------------------------------------

    @Test
    void addToCart_withBlankProductId_returnsProblemDetail() throws Exception {
        CartItemRequest request = new CartItemRequest("", 1);

        mockMvc.perform(post("/api/cart/user-1/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_PROBLEM_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors[0].field").value("productId"));
    }

    @Test
    void addToCart_withZeroQuantity_returns400() throws Exception {
        CartItemRequest request = new CartItemRequest("prod-1", 0);

        mockMvc.perform(post("/api/cart/user-1/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addToCart_withNegativeQuantity_returns400() throws Exception {
        CartItemRequest request = new CartItemRequest("prod-1", -5);

        mockMvc.perform(post("/api/cart/user-1/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    // -------------------------------------------------------------------------
    // POST /api/cart/{userId}/items — product not found → 404 ProblemDetail
    // -------------------------------------------------------------------------

    @Test
    void addToCart_productNotFound_returns404ProblemDetail() throws Exception {
        CartItemRequest request = new CartItemRequest("nonexistent", 1);
        when(cartService.addToCart("user-1", "nonexistent", 1))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found in Catalog"));

        mockMvc.perform(post("/api/cart/user-1/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_PROBLEM_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Product not found in Catalog"));
    }

    // -------------------------------------------------------------------------
    // DELETE /api/cart/{userId}/items/{productId}
    // -------------------------------------------------------------------------

    @Test
    void removeItem_returns200() throws Exception {
        Cart cart = new Cart("user-1");

        when(cartService.removeItem("user-1", "prod-1")).thenReturn(cart);

        mockMvc.perform(delete("/api/cart/user-1/items/prod-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("user-1"))
                .andExpect(jsonPath("$.items").isEmpty());
    }

    // -------------------------------------------------------------------------
    // DELETE /api/cart/{userId}
    // -------------------------------------------------------------------------

    @Test
    void clearCart_returns204() throws Exception {
        doNothing().when(cartService).clearCart("user-1");

        mockMvc.perform(delete("/api/cart/user-1"))
                .andExpect(status().isNoContent());
    }

    // -------------------------------------------------------------------------
    // PATCH /api/cart/{userId}/items/{productId}?quantity=N
    // -------------------------------------------------------------------------

    @Test
    void updateQuantity_returns200() throws Exception {
        Cart cart = new Cart("user-1");
        cart.getItems().add(new CartItem("prod-1", 10));

        when(cartService.updateQuantity("user-1", "prod-1", 10)).thenReturn(cart);

        mockMvc.perform(patch("/api/cart/user-1/items/prod-1")
                        .param("quantity", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(10));
    }
}
