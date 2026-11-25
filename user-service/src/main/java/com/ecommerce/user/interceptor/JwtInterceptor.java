package com.ecommerce.user.interceptor;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.utils.JwtUtil;

import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component 
public class JwtInterceptor implements HandlerInterceptor {
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        
        // 从 Header 中获取 Token
        String token = request.getHeader("Authorization");
        if (token == null || token.isEmpty()) {
            throw new BusinessException(401, "未登录, 请先登录");
        }
        try{
            // 解析 Token
            Claims claims = JwtUtil.parseToken(token);
            // 可以将 userId 存入 request 中，方便后续 Controller 使用
            Long userId = ((Number) claims.get("userId")).longValue();
            request.setAttribute("userId", userId);
            return true;
        } catch (Exception e) {
            throw new BusinessException(401, "登录已失效, 请重新登录");
        }
    }
}
