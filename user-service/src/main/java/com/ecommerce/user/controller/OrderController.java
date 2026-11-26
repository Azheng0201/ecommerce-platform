package com.ecommerce.user.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.common.result.Result;
import com.ecommerce.user.service.OrderService;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {
    
    private final OrderService orderService;

    // 提交订单
    @PostMapping("/create")
    public Result<String> createOrder(HttpServletRequest request) {
        // 获取拦截器传递的当前用户 ID
        Long userId = ((Number) request.getAttribute("userId")).longValue();
        String orderNo = orderService.createOrder(userId);
        return Result.success(orderNo);
    }
}
