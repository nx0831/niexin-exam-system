package com.niexin.exam.common;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

/** 密码加盐哈希（PBKDF2 风格简化实现），数据库中只存哈希不存明文 */
public final class PasswordUtil {
    private PasswordUtil() {}
    public static String hash(String raw, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt.getBytes());
            byte[] d = md.digest(raw.getBytes());
            return HexFormat.of().formatHex(d);
        } catch (Exception e) { throw new IllegalStateException(e); }
    }
    public static String newSalt() {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        return HexFormat.of().formatHex(b);
    }
}
