package com.ecommerce.user.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.result.Result;
import com.ecommerce.user.dto.ProductDTO;
import com.ecommerce.user.entity.CartItem;
import com.ecommerce.user.entity.Order;
import com.ecommerce.user.entity.OrderItem;
import com.ecommerce.user.mapper.CartItemMapper;
import com.ecommerce.user.mapper.OrderItemMapper;
import com.ecommerce.user.mapper.OrderMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {
    
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final CartItemMapper cartItemMapper;
    private final RestTemplate restTemplate;

    /**
     * 下单核心逻辑
     * @param userId 当前登录用户ID
     * @return 生成的订单号
     */
    @Transactional(rollbackFor = Exception.class) // 开启本地事务，任何异常都会回滚
    public String createOrder(Long userId) {
        // 1. 查询当前用户的购物车
        List<CartItem> cartItems = cartItemMapper.selectList(
            new LambdaQueryWrapper<CartItem>().eq(CartItem::getUserId, userId)
        );
        if (cartItems.isEmpty()) {
            throw new BusinessException("购物车为空，无法下单");
        }

        // 2. 计算总价，并校验商品
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (CartItem cartItem : cartItems) {
            // 远程获取真实商品信息
            String url = "http://localhost:8081/product/" + cartItem.getProductId();
            // 使用 ParameterizedTypeReference 保留泛型信息
            ParameterizedTypeReference<Result<ProductDTO>> typeRef = new ParameterizedTypeReference<Result<ProductDTO>>() {};
            ResponseEntity<Result<ProductDTO>> response = 
                restTemplate.exchange(url, HttpMethod.GET, null, typeRef);

            Result<ProductDTO> result = response.getBody();

            
            if (result == null || result.getCode() != 200 || result.getData() == null) {
                throw new BusinessException("商品[" + cartItem.getProductId() + "]不存在或已下架");
            }

            ProductDTO product = result.getData();

            // 2. 累加真实总价
            totalAmount = totalAmount.add(product.getPrice().multiply(new BigDecimal(cartItem.getQuantity())));
        }

        // 3. 生成订单号 （时间戳 + 6位随机数）
        String orderNo = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                         + ThreadLocalRandom.current().nextInt(100000, 999999);

        // 4. 保存订单主表
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setTotalAmount(totalAmount);
        order.setStatus(0); // 0：待支付
        orderMapper.insert(order);

        // 5. 扣减库存 & 保存订单明细表
        for (CartItem cartItem : cartItems) {
             // 远程获取真实商品信息
            String url = "http://localhost:8081/product/" + cartItem.getProductId();
            // 使用 ParameterizedTypeReference 保留泛型信息
            ParameterizedTypeReference<Result<ProductDTO>> typeRef = new ParameterizedTypeReference<Result<ProductDTO>>() {};
            ResponseEntity<Result<ProductDTO>> response = 
                restTemplate.exchange(url, HttpMethod.GET, null, typeRef);

            Result<ProductDTO> result = response.getBody();
            ProductDTO product = result.getData();

            // 5.1 远程调用扣减库存
            String deductUrl = "http://localhost:8081/product/deduct/" + cartItem.getProductId() + "?quantity=" + cartItem.getQuantity();
            try {
                Result<?> deductResult = restTemplate.postForObject(deductUrl, null, Result.class);
                if (deductResult == null || deductResult.getCode() != 200) {
                    // 如果扣库存失败，抛出异常，触发回滚
                    throw new BusinessException("扣减库存失败，商品ID：" + cartItem.getProductId());
                }
            } catch (Exception e) {
                log.error("调用扣减库存失败", e);
                throw new BusinessException("系统繁忙，下单失败");
            }

            // 5.2 保存订单明细
            OrderItem orderItem = new OrderItem();
            orderItem.setOrderId(order.getId());
            orderItem.setProductId(cartItem.getProductId());
            orderItem.setProductName(product.getName()); 
            orderItem.setPrice(product.getPrice()); 
            orderItem.setQuantity(cartItem.getQuantity());
            orderItemMapper.insert(orderItem);
        }

        // 6. 清空当前用户的购物车
        cartItemMapper.delete(new LambdaQueryWrapper<CartItem>().eq(CartItem::getUserId, userId));

        return orderNo;
    }
}
