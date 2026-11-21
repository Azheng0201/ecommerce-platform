package com.ecommerce.product.controller;

import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.result.Result;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/product")
@RequiredArgsConstructor // Lombok 注解，自动生成构造器注入
public class ProductController {

    private final ProductMapper productMapper;

    @GetMapping("/list")
    public Result<List<Product>> list() {
        List<Product> products = productMapper.selectList(null);
        return Result.success(products);
    }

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
