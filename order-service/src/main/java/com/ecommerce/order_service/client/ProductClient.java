package com.ecommerce.order_service.client;

import com.ecommerce.order_service.dto.ProductResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "product-service", url = "${services.product-service.url}", fallback = ProductClientFallback.class)
public interface ProductClient {

    // 💡 Fetch all products at once using a list of IDs
    @GetMapping("/api/products/batch")
    List<ProductResponse> getProductsByIds(@RequestParam("ids") List<String> ids);
}
