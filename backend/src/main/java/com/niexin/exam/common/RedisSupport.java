package com.niexin.exam.common;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Redis 辅助类。
 * 任务书要求缓存使用 Redis，这里把题目分类缓存和令牌黑名单都走 Redis。
 * 本机没启动 Redis 时先落到内存，保证开发和测试还能继续跑，启动 Redis 后会自动切回真实缓存。
 */
@Component
public class RedisSupport {

    @Autowired
    private StringRedisTemplate redis;

    /**
     * 本地兜底缓存。Redis 不可用时用它顶一下，避免整个系统直接报错。
     */
    private final Map<String, String> localCache = new ConcurrentHashMap<>();

    /**
     * 判断 Redis 是否真的连得上。
     */
    public boolean isAvailable() {
        try {
            redis.hasKey("exam:ping");
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 写缓存。seconds 为 0 表示永不过期。
     */
    public void set(String key, String value, long seconds) {
        if (key == null || value == null) {
            return;
        }
        localCache.put(key, value);
        try {
            if (seconds > 0) {
                redis.opsForValue().set(key, value, Duration.ofSeconds(seconds));
            } else {
                redis.opsForValue().set(key, value);
            }
        } catch (Exception ignored) {
            // Redis 没启动时不中断业务，本地缓存已经写入
        }
    }

    /**
     * 读缓存。优先读 Redis，读不到再退回到本地缓存。
     */
    public String get(String key) {
        if (key == null) {
            return null;
        }
        try {
            String value = redis.opsForValue().get(key);
            if (value != null) {
                localCache.put(key, value);
                return value;
            }
        } catch (Exception ignored) {
            // 走本地兜底
        }
        return localCache.get(key);
    }

    /**
     * 判断某个 key 是否存在。
     */
    public boolean exists(String key) {
        if (key == null) {
            return false;
        }
        try {
            if (Boolean.TRUE.equals(redis.hasKey(key))) {
                return true;
            }
        } catch (Exception ignored) {
            // 走本地兜底
        }
        return localCache.containsKey(key);
    }

    /**
     * 删除缓存。分类变更、令牌清理时会用到。
     */
    public void delete(String key) {
        if (key == null) {
            return;
        }
        localCache.remove(key);
        try {
            redis.delete(key);
        } catch (Exception ignored) {
            // Redis 不可用时本地已经删掉
        }
    }
}
