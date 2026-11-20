package com.ecommerce.product.controller;

import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.result.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/product")
public class ProductController {

    @GetMapping("/test")
    public Result<String> test(){
        return Result.success("商品服务启动成功");
    }

    // 测试全局异常拦截
    @GetMapping("/error")
    public Result<String> error(){
        throw new BusinessException("测试业务异常抛出");
    }
}
