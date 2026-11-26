package com.ecommerce.user.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ecommerce.user.entity.Order;

@Mapper 
public interface OrderMapper extends BaseMapper<Order> {
    
}
