package com.ecommerce.product.mq;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import com.ecommerce.product.mapper.ProductMapper;
import com.ecommerce.product.service.ProductService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class StockConsumer {
    
    private final ProductMapper productMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    // 监听队列
    @RabbitListener(queues = "stock.queue")
    public void handleStockDeduct(Map<String, Object> msg) {
        String orderNo = (String) msg.get("orderNo");
        Long productId = Long.valueOf(msg.get("productId").toString());
        Integer quantity = Integer.valueOf(msg.get("quantity").toString());

        log.info("收到扣减库存消息: 订单号={}, 商品ID={}", orderNo, productId);

        // 1. 幂等性校验：如果已经处理过这个消息，就直接返回
        String idempotentKey = "stock:deducted:" + orderNo + ":" + productId;
        Boolean isAbsent = redisTemplate.opsForValue().setIfAbsent(idempotentKey, "1", 24, TimeUnit.HOURS);

        if (Boolean.FALSE.equals(isAbsent)) {
            log.warn("消息重复消费，已忽略，订单号={}", orderNo);
            return;
        }
        try {
            // 2. 执行数据库乐观锁扣减
            int rows = productMapper.deductStock(productId, quantity);
            if (rows == 0) {
                log.error("库存不足，扣减失败：商品ID={}", productId);
                // 真实场景需要回滚订单状态，这里简化
                throw new RuntimeException("库存不足");
            }

            // 3. 删除缓存
            redisTemplate.delete("product:" + productId);
            log.info("库存扣减成功，商品ID={}，扣除数量={}", productId, quantity); 

        } catch (Exception e) {
            log.error("扣减库存异常", e);
            // 删除幂等性标记，让消息可以重试
            redisTemplate.delete(idempotentKey);
            throw e; // 抛出异常，让 MQ 重新投递
        }
    }
}
