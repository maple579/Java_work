package com.campus.client;

import com.campus.common.dto.UserInfo;

/** 当前窗口登录的用户。每个客户端进程只有一个登录用户。 */
public final class AppContext {
    private static volatile UserInfo currentUser;

    private AppContext() {
    }

    public static UserInfo currentUser() {
        return currentUser;
    }

    public static void setCurrentUser(UserInfo user) {
        currentUser = user;
    }
}
