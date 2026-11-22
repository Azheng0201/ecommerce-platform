package com.ecommerce.product.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductUpdateDTO {
    @NotNull(message = "商品ID不能为空")
    private Long id;

    private String name;

    @Min(value = 0, message = "商品价格不能小于0")
    private BigDecimal price;

    @Min(value = 0, message = "库存不能小于0")
    private Integer stock;

    private Integer status;
}
