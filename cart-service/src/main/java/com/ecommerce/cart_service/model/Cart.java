package com.ecommerce.cart_service.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@RedisHash(value = "cart:items", timeToLive = 604800)        // value: Defines the "prefix" (namespace); timeToLive: in seconds
public class Cart {

    @Id
    private String userId; // This will hold the userId

    private List<CartItem> items = new ArrayList<>();

    public Cart(String userId) {
        this.userId = userId;
    }

}
