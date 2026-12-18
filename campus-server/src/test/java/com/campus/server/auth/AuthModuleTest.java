package com.campus.server.auth;

import com.campus.common.dto.LoginReq;
import com.campus.common.dto.UserInfo;
import com.campus.common.model.Role;
import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import com.campus.server.core.HandlerRegistry;
import com.campus.server.core.Session;
import com.campus.server.db.Db;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** B03 登录测试。需要先执行 sql/schema.sql 和 sql/data.sql，否则自动跳过。 */
class AuthModuleTest {
    private final HandlerRegistry registry = new HandlerRegistry();

    @BeforeEach
    void setUp() {
        TestDb.require();
        new AuthModule().register(registry);
    }

    /** 模拟客户端发一条消息，直接交给分发器，不经过网络。 */
    private Message send(Session session, MessageType type, Object data) {
        return registry.dispatch(session, Message.request("test", type, Json.toTree(data)));
    }

    @Test
    void loginSuccess() {
        Session session = new Session();
        Message resp = send(session, MessageType.LOGIN, new LoginReq("student01", "123456"));

        assertEquals(ResultCode.OK, resp.code());
        UserInfo user = Json.fromTree(resp.data(), UserInfo.class);
        assertEquals(Role.STUDENT, user.role());
        assertTrue(session.isLoggedIn());
    }

    @Test
    void wrongPassword() {
        Session session = new Session();
        Message resp = send(session, MessageType.LOGIN, new LoginReq("student01", "wrong"));

        assertEquals("密码错误", resp.message());
        assertFalse(session.isLoggedIn());
    }

    @Test
    void unknownAccount() {
        Message resp = send(new Session(), MessageType.LOGIN, new LoginReq("nobody", "123456"));
        assertEquals("账号不存在", resp.message());
    }

    @Test
    void disabledAccount() throws Exception {
        setEnabled("rider02", false);
        try {
            Message resp = send(new Session(), MessageType.LOGIN, new LoginReq("rider02", "123456"));
            assertEquals("账号已被禁用", resp.message());
        } finally {
            setEnabled("rider02", true);  // 无论成功失败都恢复，不影响其他测试
        }
    }

    @Test
    void logout() {
        Session session = new Session();
        send(session, MessageType.LOGIN, new LoginReq("student01", "123456"));
        send(session, MessageType.LOGOUT, null);

        assertFalse(session.isLoggedIn());
        assertEquals(ResultCode.NOT_LOGGED_IN, send(session, MessageType.MY_PROFILE, null).code());
    }

    private static void setEnabled(String username, boolean enabled) throws Exception {
        Db.withConnection(conn -> {
            var ps = conn.prepareStatement("UPDATE users SET enabled = ? WHERE username = ?");
            ps.setBoolean(1, enabled);
            ps.setString(2, username);
            return ps.executeUpdate();
        });
    }
}
