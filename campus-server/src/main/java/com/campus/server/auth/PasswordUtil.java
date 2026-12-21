package com.campus.server.auth;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** p1 代表 PBKDF2-HMAC-SHA256 60 万轮。编码后放得进原有的 CHAR(64)。 */
final class PasswordUtil {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder BASE64 = Base64.getEncoder().withoutPadding();

    private PasswordUtil() {}

    static String hash(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return "p1$" + BASE64.encodeToString(salt) + "$" + BASE64.encodeToString(derive(password, salt));
    }

    static boolean matches(String password, String stored) {
        // 兼容自行创建的旧版账号，首次登录成功后改存带盐的版本。
        if (stored.matches("[0-9a-f]{64}")) {
            try {
                byte[] old = MessageDigest.getInstance("SHA-256").digest(password.getBytes(StandardCharsets.UTF_8));
                return MessageDigest.isEqual(old, HexFormat.of().parseHex(stored));
            } catch (GeneralSecurityException e) {
                throw new IllegalStateException(e);
            }
        }
        String[] parts = stored.split("\\$");
        if (parts.length != 3 || !parts[0].equals("p1")) return false;
        try {
            byte[] salt = Base64.getDecoder().decode(parts[1]);
            byte[] expected = Base64.getDecoder().decode(parts[2]);
            return salt.length == 16 && MessageDigest.isEqual(expected, derive(password, salt));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derive(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 600_000, 224);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("密码处理失败", e);
        } finally {
            spec.clearPassword();
        }
    }
}
