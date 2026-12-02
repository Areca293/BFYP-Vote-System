package com.example.common;

import cn.hutool.crypto.SecureUtil;
import cn.hutool.crypto.digest.BCrypt;

import java.nio.charset.StandardCharsets;

public final class PasswordHashes {
    public static boolean validForNewPassword(String password) {
        return password != null && password.length() >= 8 && fitsBcrypt(password);
    }

    public static boolean fitsBcrypt(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    public static String hash(String password) {
        return BCrypt.hashpw(password);
    }

    public static boolean legacy(String hash) {
        return hash != null && hash.matches("(?i)[0-9a-f]{32}");
    }

    public static boolean matches(String password, String hash) {
        if (password == null || hash == null) return false;
        if (legacy(hash)) return SecureUtil.md5(password).equalsIgnoreCase(hash);
        if (!hash.startsWith("$2") || !fitsBcrypt(password)) return false;
        try {
            return BCrypt.checkpw(password, hash);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private PasswordHashes() {}
}
