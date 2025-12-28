package com.ecommerce.cart_service.controller;

import com.ecommerce.cart_service.dto.CartItemRequest;
import com.ecommerce.cart_service.model.Cart;
import com.ecommerce.cart_service.model.CartItem;
import com.ecommerce.cart_service.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping("/{userId}")
    @ResponseStatus(HttpStatus.OK)
    public Cart getCart(@PathVariable String userId) {
        return cartService.getCart(userId);
    }

    @PostMapping("/{userId}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public Cart addItemToCart(@PathVariable String userId, @RequestBody CartItemRequest cartItemRequest) {
        // For this task, we transform the DTO into our CartItem model.
        // Note: In a full system, you'd fetch productName and price from Product Service here.
        CartItem item = new CartItem();
        item.setProductId(cartItemRequest.productId());
        item.setQuantity(cartItemRequest.quantity());

        // Defaulting these for now until Product Service integration
        item.setProductName("Product " + cartItemRequest.productId());
        item.setPrice(java.math.BigDecimal.ZERO);

        return cartService.addToCart(userId, item);
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearCart(@PathVariable String userId) {
        cartService.clearCart(userId);
    }
}
