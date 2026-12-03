package com.niexin.exam.common;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类。
 * 密钥从环境变量读取，代码里不写死任何密钥。
 */
@Component
public class JwtUtil {

    private final SecretKey key;

    private final long expireMs;

    public JwtUtil(@Value("${exam.jwt.secret:}") String secret,
                   @Value("${exam.jwt.expire-ms:3600000}") long expireMs) {
        // 本地开发没配环境变量时，临时生成一个随机密钥，避免仓库里出现固定密钥
        String value = (secret == null || secret.isBlank())
                ? ("dev-" + System.nanoTime() + "-" + Math.random())
                : secret;
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            value = (value + "01234567890123456789012345678901").substring(0, 32);
            bytes = value.getBytes(StandardCharsets.UTF_8);
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.expireMs = expireMs;
    }

    /**
     * 签发令牌，把用户 id、用户名和角色写进 claims。
     */
    public String issue(Long userId, String username, String role) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("uid", userId);
        claims.put("username", username);
        claims.put("role", role);

        return Jwts.builder()
                .setClaims(claims)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expireMs))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * 解析令牌，取出里面的用户信息。
     */
    public Map<String, Object> parse(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
        Map<String, Object> result = new HashMap<>();
        result.put("uid", claims.get("uid"));
        result.put("username", claims.get("username"));
        result.put("role", claims.get("role"));
        return result;
    }

    public long getExpireMs() {
        return expireMs;
    }
}
