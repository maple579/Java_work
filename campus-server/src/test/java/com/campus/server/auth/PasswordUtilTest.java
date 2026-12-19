package com.campus.server.auth;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilTest {
    @Test
    void uniqueSaltsFitOriginalColumn() {
        String password = "校园账号 2026";
        String hash = PasswordUtil.hash(password);
        assertTrue(hash.length() <= 64);
        assertNotEquals(hash, PasswordUtil.hash(password));
        assertTrue(PasswordUtil.matches(password, hash));
        assertFalse(PasswordUtil.matches("incorrect", hash));
        assertFalse(PasswordUtil.matches(password, "p1$bad$format"));
    }
}
