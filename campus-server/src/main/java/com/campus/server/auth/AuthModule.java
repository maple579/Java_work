package com.campus.server.auth;

import com.campus.server.core.HandlerModule;
import com.campus.server.core.HandlerRegistry;

/**
 * 账号（负责人 B）。
 * 待注册：LOGIN、LOGOUT、MY_PROFILE。
 * 登录成功后调用 session.login(userInfo)；密码按 SHA-256 十六进制与 users.password_hash 比对；
 * 已禁用（enabled = 0）的账号不能登录。
 */
public class AuthModule implements HandlerModule {
    @Override
    public void register(HandlerRegistry registry) {
        // registry.register(MessageType.LOGIN, (Session s, LoginReq req) -> ...);
    }
}
