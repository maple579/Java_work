package com.campus.delivery.client.session;

import com.campus.delivery.common.dto.UserProfile;

/**
 * 当前登录会话。
 */
public final class SessionContext {

    private static volatile UserProfile current;

    private SessionContext() {
    }

    public static UserProfile get() {
        return current;
    }

    public static void set(UserProfile profile) {
        current = profile;
    }

    public static void clear() {
        current = null;
    }
}
