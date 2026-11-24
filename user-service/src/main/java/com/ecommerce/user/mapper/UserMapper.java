package com.ecommerce.user.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ecommerce.user.entity.User;

@Mapper 
public interface UserMapper extends BaseMapper<User> {

}
