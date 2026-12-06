package com.ecommerce.product.aspect;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.ecommerce.common.annotation.RequireRole;
import com.ecommerce.common.exception.BusinessException;

import jakarta.servlet.http.HttpServletRequest;

@Aspect
@Component
public class RoleCheckAspect {
    @Before("@annotation(com.ecommerce.common.annotation.RequireRole)")
    public void checkRole(JoinPoint joinPoint) {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        // 从网关注入的 Header 中获取用户角色
        String userRoles = request.getHeader("X-User-Roles");

        // 获取方法上的注解
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        RequireRole requireRole = signature.getMethod().getAnnotation(RequireRole.class);
        String requiredRole = requireRole.value();

        if (userRoles == null || !userRoles.contains(requiredRole)) {
            throw new BusinessException(403, "权限不足，拒绝访问");
        }
    }
}
