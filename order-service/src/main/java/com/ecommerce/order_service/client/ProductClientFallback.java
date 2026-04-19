package com.ecommerce.order_service.client;

import com.ecommerce.order_service.dto.ProductResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Slf4j
@Component
public class ProductClientFallback implements ProductClient {

    @Override
    public List<ProductResponse> getProductsByIds(List<String> ids) {
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "product-service is unavailable");
    }
}
