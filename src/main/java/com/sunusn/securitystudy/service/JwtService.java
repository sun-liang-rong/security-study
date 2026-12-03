package com.sunusn.securitystudy.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {
    @Value("${app.jwt.secret}")
    private String secret;
    @Value("${app.jwt.expiration}")
    private Long expiration;
    private SecretKey KEY;

    @PostConstruct
    public void init() {
        this.KEY = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
    public String generateToken(String username) {
        return Jwts.builder()
                .subject(username) // 主题，这里存储用户名
                .issuedAt(new Date(System.currentTimeMillis())) // 签发时间
                .expiration(new Date(System.currentTimeMillis() + expiration)) // 过期时间
                .signWith(KEY) // 签名算法和密钥
                .compact(); // 生成JWT字符串
    }
    // 解析token 获取用户名
    public String parseToken(String token) {
        return Jwts.parser()
                .verifyWith(KEY) // 验证签名
                .build() // 构建解析器
                .parseSignedClaims(token) // 解析JWT字符串
                .getPayload() // 获取有效载荷
                .getSubject(); // 获取用户名
    }
    // 判断token是否有效
    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
