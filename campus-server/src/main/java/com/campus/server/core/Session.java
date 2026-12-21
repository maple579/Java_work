package com.campus.server.core;

import com.campus.common.dto.UserInfo;
import com.campus.common.model.Role;

/** 一个客户端连接的会话，记录当前登录的用户。每个连接一个实例。 */
public class Session {
    private volatile UserInfo user;

    public void login(UserInfo user) {
        this.user = user;
    }

    public void logout() {
        this.user = null;
    }

    public boolean isLoggedIn() {
        return user != null;
    }

    /** 当前用户；未登录时为 null。 */
    public UserInfo user() {
        return user;
    }

    public long userId() {
        UserInfo u = requireUser();
        return u.id();
    }

    public Role role() {
        UserInfo u = user;
        return u == null ? null : u.role();
    }

    private UserInfo requireUser() {
        UserInfo u = user;
        if (u == null) {
            throw new BizException(com.campus.common.protocol.ResultCode.NOT_LOGGED_IN, "请先登录");
        }
        return u;
    }
}
