package com.ecommerce.user.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.result.Result;
import com.ecommerce.common.utils.JwtUtil;
import com.ecommerce.user.dto.UserLoginDTO;
import com.ecommerce.user.entity.User;
import com.ecommerce.user.mapper.SysRoleMapper;
import com.ecommerce.user.mapper.UserMapper;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.GetMapping;


@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {
    
    private final UserMapper userMapper;
    // 密码加密器，直接 new 也可以，企业一般注册为 Bean
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final SysRoleMapper sysRoleMapper;

    // 注册
    @PostMapping("/register")
    public Result<Void> register(@RequestBody @Valid UserLoginDTO dto) {
        // 1. 检查用户名是否重复
        Long count = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (count > 0) {
            throw new BusinessException("用户名已存在");
        }

        // 2. 密码加密
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        userMapper.insert(user);
        return Result.success();
    }

    // 登录
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody @Valid UserLoginDTO dto) {
        // 1. 根据用户名查询用户
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (user == null) {
            throw new BusinessException("用户名或密码错误");
        }

        // 2. 校验密码
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException("密码错误");
        }

        // 3. 查询用户角色
        List<String> roles = sysRoleMapper.findRoleNamesByUserId(user.getId());
        String roleStr = roles.isEmpty() ? "USER" : String.join(",", roles);

        String token = JwtUtil.generateToken(user.getId(), user.getUsername(), roleStr);

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("username", user.getUsername());
        data.put("roles", roles);
        return Result.success(data);
    }

    @GetMapping("/info")
    public Result<User> getUserInfo(@RequestHeader("X-User-Id") Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        return Result.success(user);
    }
    
}
