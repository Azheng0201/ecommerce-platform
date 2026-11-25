package com.ecommerce.user.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.result.Result;
import com.ecommerce.user.entity.CartItem;
import com.ecommerce.user.mapper.CartItemMapper;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@Slf4j
@RestController 
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {
    
    private final CartItemMapper cartItemMapper;
    private final RestTemplate restTemplate;

    // 添加商品到购物车
    @PostMapping("/add")
    public Result<Void> addToCart(@RequestParam Long productId, @RequestParam Integer quantity, HttpServletRequest request) {
        // 1. 从拦截器存入的 request 中获取当前登录的 userId
        Long userId = (Long) request.getAttribute("userId");

        // 2. 跨服务调用：查询商品是否存在
        String url = "http://localhost:8081/product/" + productId;
        try {
            Result<?> productResult = restTemplate.getForObject(url, Result.class);
            if (productResult == null || productResult.getCode() != 200) {
                throw new BusinessException("商品不存在");
            }
        } catch (Exception e) {
            log.error("调用商品服务失败", e);
            throw new BusinessException("商品服务异常，请稍后再试");
        }

        // 3. 判断用户购物车里是否已经有这个商品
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
