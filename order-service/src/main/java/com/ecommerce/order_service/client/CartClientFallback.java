package com.ecommerce.order_service.client;

import com.ecommerce.order_service.dto.CartResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Component
public class CartClientFallback implements CartClient {

    @Override
    public CartResponse getCartByUserId(String userId) {
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "cart-service is unavailable");
    }

    @Override
    public void clearCart(String userId) {
        log.warn("cart-service unavailable, could not clear cart for user: {}", userId);
    }
}
