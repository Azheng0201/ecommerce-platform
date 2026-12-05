package com.ecommerce.order.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.ecommerce.common.result.Result;
import com.ecommerce.order.dto.ProductDTO;

// name 指定要调用的服务名（Nacos 里的服务名）
@FeignClient(name = "product-service", fallback = ProductFeignFallback.class) // 指定降级类
public interface ProductFeignClient {
    
    // 这里的路径和参数必须和 product-service 里的 Controller 完全一致
    @GetMapping("/product/{id}")
    Result<ProductDTO> getProductById(@PathVariable("id") Long id);

    @PostMapping("/product/deduct/{id}")
    Result<Void> deductStock(@PathVariable("id") Long id, @RequestParam("quantity") Integer quantity);
}
