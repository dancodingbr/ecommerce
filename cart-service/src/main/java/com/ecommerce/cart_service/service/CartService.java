package com.ecommerce.cart_service.service;

import com.ecommerce.cart_service.model.Cart;
import com.ecommerce.cart_service.model.CartItem;
import com.ecommerce.cart_service.repository.CartRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;

    public Cart getCart(String userId) {
        // Return the existing cart or a new empty one if it doesn't exist in Redis
        return cartRepository.findById(userId)
                .orElse(new Cart(userId));
    }

    public Cart addToCart(String userId, CartItem newItem) {
        Cart cart = getCart(userId);

        // Add new item to the list
        cart.getItems().add(newItem);

        return cartRepository.save(cart);
    }

    public void clearCart(String userId) {
        cartRepository.deleteById(userId);
    }

}
