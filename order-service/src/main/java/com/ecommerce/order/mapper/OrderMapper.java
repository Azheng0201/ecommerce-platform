package com.ecommerce.order.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ecommerce.order.entity.Order;

@Mapper 
public interface OrderMapper extends BaseMapper<Order> {
    
}
