package com.niexin.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.niexin.exam.common.ApiException;
import com.niexin.exam.common.JwtUtil;
import com.niexin.exam.common.PasswordUtil;
import com.niexin.exam.common.RedisSupport;
import com.niexin.exam.entity.SysUser;
import com.niexin.exam.entity.TokenBlacklist;
import com.niexin.exam.mapper.SysUserMapper;
import com.niexin.exam.mapper.TokenBlacklistMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 用户与权限业务类。
 * 负责注册、登录、角色区分，以及令牌签发和失效。
 */
@Service
public class AuthService {

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private TokenBlacklistMapper blacklistMapper;

    @Autowired
    private JwtUtil jwt;

    @Autowired
    private RedisSupport redisSupport;

    /**
     * 注册用户。密码加盐后取哈希存库，数据库里不保存明文密码。
     */
    @Transactional
    public Long register(String username, String rawPassword, String role) {
        if (username == null || username.isBlank() || rawPassword == null || rawPassword.isBlank()) {
            throw new ApiException(400, "用户名与密码不能为空");
        }
        Set<String> roles = new HashSet<>();
        roles.add("student");
        roles.add("teacher");
        roles.add("admin");
        if (!roles.contains(role)) {
            throw new ApiException(400, "角色非法");
        }
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getUsername, username).eq(SysUser::getDeleted, 0);
        Long exists = userMapper.selectCount(wrapper);
        if (exists != null && exists > 0) {
            throw new ApiException(409, "用户名已存在");
        }

        String salt = PasswordUtil.newSalt();
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setRole(role);
        user.setPasswordHash(salt + ":" + PasswordUtil.hash(rawPassword, salt));
        user.setDeleted(0);
        userMapper.insert(user);
        return user.getId();
    }

    /**
     * 登录。校验密码通过后签发 JWT，返回令牌和角色信息。
     */
    public Map<String, Object> login(String username, String rawPassword) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getUsername, username).eq(SysUser::getDeleted, 0);
        SysUser user = userMapper.selectOne(wrapper);
        if (user == null) {
            throw new ApiException(401, "用户名或密码错误");
        }
        String[] parts = user.getPasswordHash().split(":", 2);
        if (parts.length != 2 || !PasswordUtil.hash(rawPassword, parts[0]).equals(parts[1])) {
            throw new ApiException(401, "用户名或密码错误");
        }
        String token = jwt.issue(user.getId(), user.getUsername(), user.getRole());

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("role", user.getRole());
        result.put("userId", user.getId());
        return result;
    }

    /**
     * 令牌失效。把令牌写进黑名单，之后的请求一律拒绝。
     */
    @Transactional
    public void invalidate(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        // Redis 里放一份，鉴权时第一个请求就能拦住；数据库里也留一份审计记录
        redisSupport.set("exam:blacklist:" + token, "1", 86400);

        TokenBlacklist item = new TokenBlacklist();
        item.setToken(token);
        item.setCreatedAt(LocalDateTime.now());
        try {
            blacklistMapper.insert(item);
        } catch (Exception e) {
            // 已经失效过就什么都不做，保证幂等
        }
    }

    /**
     * 判断令牌是否在黑名单里。
     * 先查 Redis，没命中再查数据库，数据库命中后回填 Redis。
     */
    public boolean isInvalid(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        String key = "exam:blacklist:" + token;
        if (redisSupport.exists(key)) {
            return true;
        }
        LambdaQueryWrapper<TokenBlacklist> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TokenBlacklist::getToken, token);
        Long count = blacklistMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            redisSupport.set(key, "1", 86400);
            return true;
        }
        return false;
    }

    /**
     * 角色鉴权。不在允许的角色列表里就抛 403。
     */
    public void requireRole(String token, String... allowed) {
        if (token == null || token.isBlank()) {
            throw new ApiException(401, "未登录");
        }
        if (isInvalid(token)) {
            throw new ApiException(401, "令牌已失效");
        }
        Map<String, Object> claims;
        try {
            claims = jwt.parse(token);
        } catch (Exception e) {
            throw new ApiException(401, "令牌无效或已过期");
        }
        String role = String.valueOf(claims.get("role"));
        for (String item : allowed) {
            if (item.equals(role)) {
                return;
            }
        }
        throw new ApiException(403, "越权访问：需要角色 " + String.join("/", allowed));
    }

    /**
     * 解析令牌，取出里面的用户信息。
     */
    public Map<String, Object> parse(String token) {
        if (isInvalid(token)) {
            throw new ApiException(401, "令牌已失效");
        }
        try {
            return jwt.parse(token);
        } catch (Exception e) {
            throw new ApiException(401, "令牌无效或已过期");
        }
    }
}
