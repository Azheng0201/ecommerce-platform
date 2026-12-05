package com.ecommerce.order.feign;

import org.springframework.stereotype.Component;

import com.ecommerce.common.result.Result;
import com.ecommerce.order.dto.ProductDTO;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component 
public class ProductFeignFallback implements ProductFeignClient {

    @Override
    public Result<ProductDTO> getProductById(Long id) {
        log.error("调用商品服务查询商品失败，触发降级！ID: {}", id);
        return Result.fail(503, "商品服务暂时不可用，请稍后再试");
    }

    @Override
    public Result<Void> deductStock(Long id, Integer quantity) {
        log.error("调用商品服务扣减库存失败，触发降级！ID: {}", id);
        return Result.fail(503, "库存服务暂时不可用，下单失败");
    }
    
}
