package com.ecommerce.product.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.result.Result;
import com.ecommerce.product.dto.ProductAddDTO;
import com.ecommerce.product.dto.ProductUpdateDTO;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.mapper.ProductMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/product")
@RequiredArgsConstructor // Lombok 注解，自动生成构造器注入
public class ProductController {

    private final ProductMapper productMapper;

    // 1. 分页查询
    @GetMapping("/page")
    public Result<Page<Product>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<Product> page = new Page<>(pageNum, pageSize);
        // 按ID倒序排列
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(Product::getId);
        return Result.success(productMapper.selectPage(page, wrapper));
    }

    // 2. 新增商品
    @PostMapping
    public Result<Void> add(@RequestBody @Valid ProductAddDTO addDTO) {
        Product product = new Product();
        BeanUtils.copyProperties(addDTO, product);
        product.setStatus(1); // 默认上架
        productMapper.insert(product);
        return Result.success();
    }

    // 3. 修改商品
    @PutMapping
    public Result<Void> update(@RequestBody @Valid ProductUpdateDTO updateDTO) {
        Product product = new Product();
        BeanUtils.copyProperties(updateDTO, product);
        productMapper.updateById(product);
        return Result.success();
    }

    // 4. 删除商品
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        productMapper.deleteById(id);
        return Result.success();
    }

    // 5. 根据ID查询
    @GetMapping("/{id}")
    public Result<Product> getById(@PathVariable Long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException("商品不存在");
        }
        return Result.success(product);
    }

    // 扣减库存（供内部服务调用）
    @PostMapping("/deduct/{id}")
    public Result<Void> deductStock(@PathVariable Long id, @RequestParam Integer quantity) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException("商品不存在");
        }
        if (product.getStock() < quantity) {
            throw new BusinessException("商品库存不足");
        }
        // 扣减库存
        product.setStock(product.getStock() - quantity);
        productMapper.updateById(product);
        return Result.success();
    }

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
