package com.ecommerce.order.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.result.Result;
import com.ecommerce.order.config.RabbitMQConfig;
import com.ecommerce.order.dto.ProductDTO;
import com.ecommerce.order.entity.CartItem;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderItem;
import com.ecommerce.order.feign.ProductFeignClient;
import com.ecommerce.order.mapper.CartItemMapper;
import com.ecommerce.order.mapper.OrderItemMapper;
import com.ecommerce.order.mapper.OrderMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {
    
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final CartItemMapper cartItemMapper;
    private final ProductFeignClient productFeignClient;
    private final RabbitTemplate rabbitTemplate;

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
            // 远程获取真实商品信息 (Feign)
            Result<ProductDTO> result = productFeignClient.getProductById(cartItem.getProductId());
            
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

        // 5. 发送异步消息去扣减库存
        for (CartItem cartItem : cartItems) {
            Map<String, Object>  msg = new HashMap<>();
            msg.put("orderNo", orderNo);
            msg.put("productId", cartItem.getProductId());
            msg.put("quantity", cartItem.getQuantity());

            // 发送消息
            rabbitTemplate.convertAndSend(
                RabbitMQConfig.STOCK_EXCHANGE,
                RabbitMQConfig.STOCK_ROUTING_KEY,
                msg
            );
            log.info("已发送扣减库存消息: 订单号={}, 商品ID={}", orderNo, cartItem.getProductId());
        }

        // 6. 保存订单明细
        for (CartItem cartItem : cartItems) {
            Result<ProductDTO> productResult = productFeignClient.getProductById(cartItem.getProductId());
            ProductDTO product = productResult.getData();

            OrderItem orderItem = new OrderItem();
            orderItem.setOrderId(order.getId());
            orderItem.setProductId(cartItem.getProductId());
            orderItem.setProductName(product.getName()); 
            orderItem.setPrice(product.getPrice()); 
            orderItem.setQuantity(cartItem.getQuantity());
            orderItemMapper.insert(orderItem);
        }

        // 7. 清空当前用户的购物车
        cartItemMapper.delete(new LambdaQueryWrapper<CartItem>().eq(CartItem::getUserId, userId));

        return orderNo;
    }

    /**
     * 模拟支付回调
     * @param orderNo 订单号
     * @param userId 当前登录用户ID
     */
    public void handlePaymentCallback(String orderNo) {
        // 1. 先查询订单是否存在
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>()
                                                .eq(Order::getOrderNo, orderNo));
        if (order == null) {
            throw new BusinessException("订单不存在");
        }

        // 2. 核心: CAS 状态流转 （乐观锁思想）
        // SQL: UPDATE orders SET status = 1 WHRER order_no = ? AND status = 0
        LambdaUpdateWrapper<Order> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Order::getOrderNo, orderNo)
                     .eq(Order::getStatus, 0) // 当前必须是待支付状态
                     .set(Order::getStatus, 1); // 更新为已支付状态
        
        int rows = orderMapper.update(null, updateWrapper);

        // 3. 判断是否更新成功
        if (rows == 0) {
            // 如果影响行数为0，说明订单状态已经不是 0 了
            Order currentOrder = orderMapper.selectOne(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo));
            if (currentOrder.getStatus() == 1) {
                log.warn("订单 {} 已经支付过，忽略本次重复回调", orderNo);
                return; // 幂等处理：直接返回成功，告诉支付网关不要再发了
            } else {
                throw new BusinessException("订单状态异常，无法支付");
            }
        }

        // 4. 只有真正成功的那个线程才会走到这里，执行后续业务
        log.info("订单 {} 支付成功，准备执行后续业务...", orderNo);
        // TODO: 增加用户积分、发送短信等...
    }
}
