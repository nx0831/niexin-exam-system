package com.niexin.exam.common;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

/** JWT 工具：密钥从环境变量读取，代码中无硬编码凭据 */
@Component
public class JwtUtil {
    private final SecretKey key;
    private final long expireMs;

    public JwtUtil(@Value("${exam.jwt.secret:}") String secret,
                   @Value("${exam.jwt.expire-ms:3600000}") long expireMs) {
        // 未配置环境变量时按当前时间生成随机密钥，避免仓库中出现固定密钥
        String s = (secret == null || secret.isBlank())
                ? ("dev-" + System.nanoTime() + "-" + Math.random())
                : secret;
        this.key = Keys.hmacShaKeyFor(s.getBytes(StandardCharsets.UTF_8).length >= 32
                ? s.getBytes(StandardCharsets.UTF_8)
                : (s + "01234567890123456789012345678901").substring(0, 32).getBytes(StandardCharsets.UTF_8));
        this.expireMs = expireMs;
    }

    public String issue(Long userId, String username, String role) {
        return Jwts.builder()
                .setClaims(Map.of("uid", userId, "username", username, "role", role))
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expireMs))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public Map<String, Object> parse(String token) {
        Claims c = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
        return Map.of("uid", c.get("uid"), "username", c.get("username"), "role", c.get("role"));
    }

    public long getExpireMs() { return expireMs; }
}
