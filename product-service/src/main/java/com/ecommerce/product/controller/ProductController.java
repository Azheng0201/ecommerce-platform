package com.ecommerce.product.controller;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ecommerce.common.annotation.RequireRole;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.result.Result;
import com.ecommerce.product.dto.ProductAddDTO;
import com.ecommerce.product.dto.ProductUpdateDTO;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.entity.ProductDoc;
import com.ecommerce.product.mapper.ProductMapper;
import com.ecommerce.product.repository.ProductRepository;
import com.ecommerce.product.service.ProductService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/product")
@RequiredArgsConstructor // Lombok 注解，自动生成构造器注入
public class ProductController {

    private final ProductMapper productMapper;
    private final ProductService productService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ProductRepository productRepository;
    private final ElasticsearchOperations elasticsearchOperations;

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
    @RequireRole("ADMIN")
    public Result<Void> add(@RequestBody @Valid ProductAddDTO addDTO) {
        Product product = new Product();
        BeanUtils.copyProperties(addDTO, product);
        product.setStatus(1); // 默认上架
        productMapper.insert(product);
        return Result.success();
    }

    // 3. 修改商品
    @PutMapping
    @RequireRole("ADMIN")
    public Result<Void> update(@RequestBody @Valid ProductUpdateDTO updateDTO) {
        Product product = new Product();
        BeanUtils.copyProperties(updateDTO, product);
        productMapper.updateById(product);
        return Result.success();
    }

    // 4. 删除商品
    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public Result<Void> delete(@PathVariable Long id) {
        productMapper.deleteById(id);
        return Result.success();
    }

    // 5. 根据ID查询
    // 使用 @SentinelResource 标注资源名，并指定限流后的兜底方法
    @GetMapping("/{id}")
    @SentinelResource(value = "getProductById", blockHandler = "handleBlock")
    public Result<Product> getById(@PathVariable Long id) {
        return Result.success(productService.getProductById(id));
    }

    // 兜底方法 方法签名必须和原方法一致，并且多一个 BlockException 参数
    public Result<Product> handleBlock(Long id, BlockException ex) {
        return Result.fail(429, "请求太火爆了，请稍后再试(被 Sentinel 限流)");
    }

    // 扣减库存（供内部服务调用）
    @PostMapping("/deduct/{id}")
    public Result<Void> deductStock(@PathVariable Long id, @RequestParam Integer quantity) {
        // 直接调用 Mapper 的原子 SQL
        int rows = productMapper.deductStock(id, quantity);
        
        if (rows == 0) {
            throw new BusinessException("库存不足或商品不存在");
        }
        // 扣减成功后，记得删除 Redis 缓存
        redisTemplate.delete("product:" + id);
        return Result.success();
    }

    // 全量同步接口
    @GetMapping ("/sync-es")
    public Result<String> syncToES() {
        // 1. 查出 MySQL 所有商品
        List<Product> products = productMapper.selectList(null);

        // 2. 转换为 ES 的文档对象
        List<ProductDoc> docs = products.stream().map(p -> {
            ProductDoc doc = new ProductDoc();
            BeanUtils.copyProperties(p, doc);
            return doc;
        }).collect(Collectors.toList());

        // 3. 批量保存到 ES
        productRepository.saveAll(docs);

        return Result.success("全量同步成功，共同步数量：" + docs.size());
    }

    // 搜索接口
    @GetMapping("/search")
    public Result<List<ProductDoc>> search(@RequestParam String keyword) {
        // 构建查询条件：匹配 name 字段
        Criteria criteria = new Criteria("name").matches(keyword);
        CriteriaQuery query = new CriteriaQuery(criteria);

        // 执行搜索
        SearchHits<ProductDoc> searchHits = elasticsearchOperations.search(query, ProductDoc.class);

        // 提取结果
        List<ProductDoc> results = searchHits.getSearchHits().stream()
                .map(hit -> hit.getContent())
                .collect(Collectors.toList());
        
        return Result.success(results);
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
