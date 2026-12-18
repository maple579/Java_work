package com.campus.server.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PasswordUtilTest {

    @Test
    void hashOf123456MatchesSeedData() {
        assertEquals("8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92",
                PasswordUtil.sha256("123456"));
    }
}
