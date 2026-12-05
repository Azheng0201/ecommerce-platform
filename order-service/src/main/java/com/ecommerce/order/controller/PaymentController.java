package com.ecommerce.order.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.common.result.Result;
import com.ecommerce.order.service.OrderService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/payment")
@RequiredArgsConstructor
public class PaymentController {
    
    private final OrderService orderService;

    // 模拟支付宝/微信的回调接口
    @PostMapping("/callback")
    public Result<String> callback(@RequestParam String orderNo) {
        // 真实场景需要验签
        orderService.handlePaymentCallback(orderNo);
        return Result.success("支付回调处理成功");
    }
}
