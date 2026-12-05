package com.ecommerce.order.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.common.result.Result;
import com.ecommerce.order.service.OrderService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {
    
    private final OrderService orderService;

    // 提交订单
    @PostMapping("/create")
    public Result<String> createOrder(@RequestHeader("X-User-Id") Long userId) {
        String orderNo = orderService.createOrder(userId);
        return Result.success(orderNo);
    }
}
