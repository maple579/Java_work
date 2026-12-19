package com.campus.server.auth;

import com.campus.common.dto.LoginReq;
import com.campus.common.dto.RechargeReq;
import com.campus.common.dto.RegisterReq;
import com.campus.common.dto.UserInfo;
import com.campus.common.model.Role;
import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import com.campus.server.ServerMain;
import com.campus.server.core.Session;
import com.campus.server.db.Db;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;

import static com.campus.common.protocol.MessageType.*;
import static org.junit.jupiter.api.Assertions.*;

/** 每个测试使用独立账号，不能对演示库写入。 */
@EnabledIfEnvironmentVariable(named = "CAMPUS_DB_URL", matches = "jdbc:mysql://[^/]+/campus_delivery_test(\\?.*)?")
class AuthModuleTest {
    private final String username = "reg_" + UUID.randomUUID().toString().substring(0, 18);
    private final String password = UUID.randomUUID().toString();

    private Message send(Session session, MessageType type, Object data) {
        var request = Message.request("test", type, Json.toTree(data));
        return ServerMain.buildRegistry().dispatch(session, Json.parseLine(Json.toLine(request)));
    }

    private Message register(Role role, Integer pickup) {
        var req = new RegisterReq(username, password, "测试用户", role, "测试档口", pickup);
        return send(new Session(), REGISTER, req);
    }

    private UserInfo login(Session session) {
        Message response = send(session, LOGIN, new LoginReq(username, password));
        assertEquals(ResultCode.OK, response.code(), response.message());
        return Json.fromTree(response.data(), UserInfo.class);
    }

    @AfterEach
    void cleanUp() throws Exception {
        Db.inTransaction(conn -> {
            assertEquals("campus_delivery_test", conn.getCatalog());
            try (var shops = conn.prepareStatement("DELETE FROM shops WHERE owner_id IN (SELECT id FROM users WHERE username = ?)");
                 var users = conn.prepareStatement("DELETE FROM users WHERE username = ?")) {
                shops.setString(1, username);
                shops.executeUpdate();
                users.setString(1, username);
                users.executeUpdate();
            }
            return null;
        });
    }

    @Test
    void logoutAndLoginKeepsIdentityAndBalance() throws Exception {
        assertEquals(ResultCode.OK, register(Role.STUDENT, null).code());
        Session first = new Session();
        UserInfo user = login(first);
        assertEquals(Role.STUDENT, user.role());
        assertEquals(new BigDecimal("100.00"), user.balance());
        assertEquals("测试用户", user.displayName());
        assertEquals(ResultCode.OK, send(first, RECHARGE, new RechargeReq(new BigDecimal("23.50"))).code());
        assertEquals(ResultCode.OK, send(first, LOGOUT, null).code());
        assertFalse(first.isLoggedIn());
        assertEquals(ResultCode.NOT_LOGGED_IN, send(first, MY_PROFILE, null).code());
        UserInfo again = login(new Session());
        assertEquals(user.id(), again.id());
        assertEquals(new BigDecimal("123.50"), again.balance());
    }

    @Test
    void wrongPasswordAndUnknownAccount() {
        Session session = new Session();
        assertEquals(ResultCode.NOT_FOUND, send(session, LOGIN, new LoginReq(username, password)).code());
        assertEquals(ResultCode.OK, register(Role.RIDER, null).code());
        assertEquals(ResultCode.FORBIDDEN, send(session, LOGIN, new LoginReq(username, "incorrect")).code());
        assertFalse(session.isLoggedIn());
        assertEquals(Role.RIDER, login(session).role());
    }

    @Test
    void retiredRoleCannotLogInWithLegacyCredentials() throws Exception {
        assertEquals(ResultCode.OK, register(Role.STUDENT, null).code());
        changeUser("UPDATE users SET role = 'ADMIN' WHERE username = ?");
        Session session = new Session();
        assertEquals(ResultCode.NOT_FOUND, send(session, LOGIN, new LoginReq(username, password)).code());
        assertFalse(session.isLoggedIn());
    }

    @Test
    void disabledAccount() throws Exception {
        assertEquals(ResultCode.OK, register(Role.RIDER, null).code());
        Session session = new Session();
        login(session);
        changeUser("UPDATE users SET enabled = 0 WHERE username = ?");
        assertEquals(ResultCode.FORBIDDEN, send(new Session(), LOGIN, new LoginReq(username, password)).code());
        assertEquals(ResultCode.FORBIDDEN, send(session, MY_PROFILE, null).code());
        assertFalse(session.isLoggedIn());
    }

    @Test
    void duplicateRegistrationCreatesOneAccount() throws Exception {
        var start = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(() -> { start.await(); return register(Role.STUDENT, null).code(); });
            var b = pool.submit(() -> { start.await(); return register(Role.STUDENT, null).code(); });
            assertEquals(java.util.Set.of(ResultCode.OK, ResultCode.BAD_REQUEST), java.util.Set.of(a.get(), b.get()));
        }
        login(new Session());
    }

    @Test
    void invalidPickupRollsBackThenShopSurvivesLogin() {
        assertEquals(ResultCode.BAD_REQUEST, register(Role.MERCHANT, 12).code());
        assertEquals(ResultCode.OK, register(Role.MERCHANT, 2).code());
        Session merchant = new Session();
        assertEquals(Role.MERCHANT, login(merchant).role());
        assertEquals(ResultCode.OK, send(merchant, MY_SHOP_PRODUCTS, null).code());
    }

    @Test
    void rejectWeakPasswordAndUnknownRole() {
        var weak = new RegisterReq(username, "123", "用户", Role.STUDENT, null, null);
        assertEquals(ResultCode.BAD_REQUEST, send(new Session(), REGISTER, weak).code());
        assertEquals(ResultCode.BAD_REQUEST, register(null, null).code());
        assertEquals(ResultCode.NOT_FOUND, send(new Session(), LOGIN, new LoginReq(username, password)).code());
    }

    private void changeUser(String sql) throws Exception {
        Db.withConnection(conn -> {
            try (var ps = conn.prepareStatement(sql)) {
                ps.setString(1, username);
                assertEquals(1, ps.executeUpdate());
                return null;
            }
        });
    }
}
