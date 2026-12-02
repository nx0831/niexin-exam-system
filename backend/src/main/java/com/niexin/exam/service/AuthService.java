package com.niexin.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.niexin.exam.common.ApiException;
import com.niexin.exam.common.JwtUtil;
import com.niexin.exam.common.PasswordUtil;
import com.niexin.exam.entity.SysUser;
import com.niexin.exam.entity.TokenBlacklist;
import com.niexin.exam.mapper.SysUserMapper;
import com.niexin.exam.mapper.TokenBlacklistMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

/** 用户与权限：登录、角色区分、令牌签发、令牌失效（黑名单） */
@Service
public class AuthService {
    private final SysUserMapper userMapper;
    private final TokenBlacklistMapper blacklistMapper;
    private final JwtUtil jwt;

    public AuthService(SysUserMapper u, TokenBlacklistMapper b, JwtUtil j) {
        this.userMapper = u; this.blacklistMapper = b; this.jwt = j;
    }

    /** 注册用户：密码加盐哈希后存储，不存明文 */
    @Transactional
    public Long register(String username, String rawPassword, String role) {
        if (username == null || username.isBlank() || rawPassword == null || rawPassword.isBlank())
            throw new ApiException(400, "用户名与密码不能为空");
        if (!java.util.Set.of("student", "teacher", "admin").contains(role))
            throw new ApiException(400, "角色非法");
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username).eq(SysUser::getDeleted, 0));
        if (exists != null && exists > 0) throw new ApiException(409, "用户名已存在");
        String salt = PasswordUtil.newSalt();
        SysUser u = new SysUser();
        u.setUsername(username);
        u.setRole(role);
        u.setPasswordHash(salt + ":" + PasswordUtil.hash(rawPassword, salt));
        u.setDeleted(0);
        userMapper.insert(u);
        return u.getId();
    }

    /** 登录：校验密码，签发 JWT */
    public Map<String, Object> login(String username, String rawPassword) {
        SysUser u = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username).eq(SysUser::getDeleted, 0));
        if (u == null) throw new ApiException(401, "用户名或密码错误");
        String[] parts = u.getPasswordHash().split(":", 2);
        if (parts.length != 2 || !PasswordUtil.hash(rawPassword, parts[0]).equals(parts[1]))
            throw new ApiException(401, "用户名或密码错误");
        String token = jwt.issue(u.getId(), u.getUsername(), u.getRole());
        return Map.of("token", token, "role", u.getRole(), "userId", u.getId());
    }

    /** 令牌失效：加入黑名单，之后携带该令牌的请求一律 401 */
    @Transactional
    public void invalidate(String token) {
        TokenBlacklist b = new TokenBlacklist();
        b.setToken(token);
        b.setCreatedAt(LocalDateTime.now());
        try { blacklistMapper.insert(b); }
        catch (Exception e) { /* 已失效则幂等 */ }
    }

    public boolean isInvalid(String token) {
        return blacklistMapper.selectCount(new LambdaQueryWrapper<TokenBlacklist>()
                .eq(TokenBlacklist::getToken, token)) > 0;
    }

    /** 角色鉴权：越权抛 403 */
    public void requireRole(String token, String... allowed) {
        if (token == null || token.isBlank()) throw new ApiException(401, "未登录");
        if (isInvalid(token)) throw new ApiException(401, "令牌已失效");
        Map<String, Object> claims;
        try { claims = jwt.parse(token); }
        catch (Exception e) { throw new ApiException(401, "令牌无效或已过期"); }
        String role = String.valueOf(claims.get("role"));
        for (String a : allowed) if (a.equals(role)) return;
        throw new ApiException(403, "越权访问：需要角色 " + String.join("/", allowed));
    }

    public Map<String, Object> parse(String token) {
        if (isInvalid(token)) throw new ApiException(401, "令牌已失效");
        try { return jwt.parse(token); }
        catch (Exception e) { throw new ApiException(401, "令牌无效或已过期"); }
    }
}
