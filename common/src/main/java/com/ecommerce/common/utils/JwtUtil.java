package com.ecommerce.common.utils;

import java.util.Date;

import javax.crypto.SecretKey;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

public class JwtUtil {
    // 生产环境必须放在配置中心，这里为了演示
    private static final String SECRET = "ecommerce-secret-key-for-jwt-demo-1234567890";
    private static final SecretKey KEY = Keys.hmacShaKeyFor(SECRET.getBytes());
    // 过期时间：24 小时
    public static final long EXPIRATION_TIME = 24 * 60 * 60 * 1000;

    // 生成 Token
    public static String generateToken(Long userId, String username, String roleStr) {
        return Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .claim("roles", roleStr)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                .signWith(KEY)
                .compact();
    }

    // 解析 Token
    public static Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(KEY)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
