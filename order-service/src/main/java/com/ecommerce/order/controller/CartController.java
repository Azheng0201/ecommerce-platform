package com.ecommerce.order.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.result.Result;
import com.ecommerce.order.entity.CartItem;
import com.ecommerce.order.feign.ProductFeignClient;
import com.ecommerce.order.mapper.CartItemMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;


@Slf4j
@RestController 
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {
    
    private final CartItemMapper cartItemMapper;
    private final ProductFeignClient productFeignClient;

    // 添加商品到购物车
    @PostMapping("/add")
    public Result<Void> addToCart(@RequestParam Long productId, @RequestParam Integer quantity, @RequestHeader("X-User-Id") Long userId) {
        // 1. Feign 跨服务调用：查询商品是否存在
        
        Result<?> productResult = productFeignClient.getProductById(productId);
        if (productResult == null || productResult.getCode() != 200) {
            throw new BusinessException(productResult != null ? productResult.getMessage() : "商品服务异常，请稍后再试");
        }

        // 2. 判断用户购物车里是否已经有这个商品
        CartItem existItem = cartItemMapper.selectOne(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getUserId, userId)
                        .eq(CartItem::getProductId, productId)
        );

        if (existItem != null) {
            // 如果已经存在，则更新数量
            existItem.setQuantity(existItem.getQuantity() + quantity);
            cartItemMapper.updateById(existItem);
        } else {
            // 如果不存在，则新增一条记录
            CartItem cartItem = new CartItem();
            cartItem.setUserId(userId);
            cartItem.setProductId(productId);
            cartItem.setQuantity(quantity);
            cartItemMapper.insert(cartItem);
        }

        return Result.success();
    }
    
}
