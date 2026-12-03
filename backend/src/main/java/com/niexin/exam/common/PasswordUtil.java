package com.niexin.exam.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * 密码工具类。
 * 数据库里只存加盐哈希，不保存明文密码。
 */
public final class PasswordUtil {

    private PasswordUtil() {
    }

    /**
     * 用给定盐值对密码做 SHA-256，返回十六进制字符串。
     */
    public static String hash(String raw, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(salt.getBytes(StandardCharsets.UTF_8));
            byte[] data = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(data);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * 生成 16 字节的随机盐。
     */
    public static String newSalt() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
