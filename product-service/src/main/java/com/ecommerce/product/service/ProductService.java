package com.ecommerce.product.service;

import java.util.concurrent.TimeUnit;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.mapper.ProductMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {
    
    private final ProductMapper productMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    public Product getProductById(Long id) {
        String cacheKey = "product:" + id;

        // 1. 先查缓存
        Object cacheObj = redisTemplate.opsForValue().get(cacheKey);
        if (cacheObj != null) {
            log.info("缓存命中，商品ID: {}", id);
            // 处理缓存穿透：如果缓存里存的是空字符串
            if ("".equals(cacheObj)) {
                throw new BusinessException("商品不存在");
            }
            return (Product) cacheObj;
        }

        // 2. 缓存未命中，尝试获取互斥锁（解决缓存击穿）
        String lockKey = "lock:product:" + id;
        // 使用 setnx 设置锁，10 秒过期
        Boolean isLock = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 10, TimeUnit.SECONDS);

        if (Boolean.TRUE.equals(isLock)) {
            try{
                // 获取锁成功，再次检查缓存
                cacheObj = redisTemplate.opsForValue().get(cacheKey);
                if (cacheObj != null) {
                    return "".equals(cacheObj) ? null : (Product) cacheObj;
                }

                log.info("未命中缓存，查数据库，商品ID: {}", id);
                // 3. 查数据库
                Product product = productMapper.selectById(id);

                if (product == null) {
                    // 4. 解决缓存穿透：数据库也没有，缓存空值
                    redisTemplate.opsForValue().set(cacheKey, "", 2, TimeUnit.MINUTES);
                    throw new BusinessException("商品不存在");
                }

                // 5. 回写缓存
                long expireTime = 30 + (long) (Math.random() * 10);
                redisTemplate.opsForValue().set(cacheKey, product, expireTime, TimeUnit.MINUTES);

                return product;
            } finally {
                // 释放锁
                redisTemplate.delete(lockKey);
            }
        } else {
            // 获取锁失败，说明有别的线程在查数据库重建缓存，当前线程休眠一下重试
            try{
                Thread.sleep(50);
                return getProductById(id); // 递归重试
            } catch (InterruptedException e) {
                throw new BusinessException("系统繁忙，请稍后再试");
            }
        }
    }
}
