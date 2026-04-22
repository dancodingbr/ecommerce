package com.ecommerce.cart_service.controller;

import com.ecommerce.cart_service.dto.CartItemRequest;
import com.ecommerce.cart_service.model.Cart;
import com.ecommerce.cart_service.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping("/{userId}")
    public Mono<ResponseEntity<Cart>> getCart(@PathVariable String userId) {
        return cartService.getCart(userId).map(ResponseEntity::ok);
    }

    @PostMapping("/{userId}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Cart> addItemToCart(@PathVariable String userId, @Valid @RequestBody CartItemRequest cartItemRequest) {
        return cartService.addToCart(userId, cartItemRequest.productId(), cartItemRequest.quantity());
    }

    @DeleteMapping("/{userId}/items/{productId}")
    public Mono<ResponseEntity<Cart>> removeItem(@PathVariable String userId, @PathVariable String productId) {
        return cartService.removeItem(userId, productId).map(ResponseEntity::ok);
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> clearCart(@PathVariable String userId) {
        return cartService.clearCart(userId);
    }

    @PatchMapping("/{userId}/items/{productId}")
    public Mono<ResponseEntity<Cart>> updateQuantity(
            @PathVariable String userId,
            @PathVariable String productId,
            @RequestParam int quantity) {
        return cartService.updateQuantity(userId, productId, quantity).map(ResponseEntity::ok);
    }
}
