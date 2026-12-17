package com.campus.client.ui.login;

import com.campus.client.net.MockTransport;
import com.campus.common.dto.Empty;
import com.campus.common.dto.LoginReq;
import com.campus.common.dto.UserInfo;
import com.campus.common.model.Role;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;

import java.math.BigDecimal;
import java.util.Map;

/** 假数据模式下的账号（负责人 B）。账号与 sql/data.sql 一致，任意密码都能登录。 */
public final class LoginMock {
    private static final Map<String, UserInfo> USERS = Map.of(
            "student01", new UserInfo(1, "student01", "张同学", Role.STUDENT, new BigDecimal("100.00")),
            "merchant01", new UserInfo(2, "merchant01", "第一食堂档口", Role.MERCHANT, BigDecimal.ZERO),
            "rider01", new UserInfo(3, "rider01", "骑手小李", Role.RIDER, BigDecimal.ZERO),
            "rider02", new UserInfo(4, "rider02", "骑手小王", Role.RIDER, BigDecimal.ZERO),
            "admin01", new UserInfo(5, "admin01", "管理员", Role.ADMIN, BigDecimal.ZERO));

    private static UserInfo current;  // 当前登录的人，给 MY_PROFILE 用

    public static void install(MockTransport mock) {
        mock.on(MessageType.LOGIN, (LoginReq req) -> {
            current = USERS.get(req.username());
            if (current == null) {
                throw new MockTransport.Fail(ResultCode.NOT_FOUND, "账号不存在");
            }
            return current;
        });
        mock.on(MessageType.LOGOUT, (Empty req) -> Empty.INSTANCE);
        mock.on(MessageType.MY_PROFILE, (Empty req) -> current);
    }
}
