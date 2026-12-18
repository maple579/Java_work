package com.campus.server.auth;

import com.campus.common.dto.Empty;
import com.campus.common.dto.LoginReq;
import com.campus.common.dto.UserInfo;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import com.campus.server.core.BizException;
import com.campus.server.core.HandlerModule;
import com.campus.server.core.HandlerRegistry;
import com.campus.server.core.Session;
import com.campus.server.db.Db;
import com.campus.server.log.OpLog;

/**
 * 账号（负责人 B，任务 B03）：登录、退出、查询自己的信息。
 * 是否登录、角色是否允许，已由分发器按 MessageType 统一检查，这里不用再管。
 */
public class AuthModule implements HandlerModule {

    @Override
    public void register(HandlerRegistry registry) {
        // 把“消息类型”和“处理函数”对应起来，类似 Python 里的 dict: {"LOGIN": login, ...}
        registry.register(MessageType.LOGIN, this::login);
        registry.register(MessageType.LOGOUT, this::logout);
        registry.register(MessageType.MY_PROFILE, this::myProfile);
    }

    private UserInfo login(Session session, LoginReq req) throws Exception {
        String username = req.username() == null ? "" : req.username().trim();
        String password = req.password() == null ? "" : req.password();
        if (username.isEmpty() || password.isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST, "请输入账号和密码");
        }

        // conn -> ... 是 lambda，相当于 Python 的 lambda conn: ...
        UserDao.UserRow row = Db.withConnection(conn -> UserDao.findByUsername(conn, username));
        if (row == null) {
            throw fail(username, ResultCode.NOT_FOUND, "账号不存在");
        }
        if (!PasswordUtil.sha256(password).equals(row.passwordHash())) {
            throw fail(username, ResultCode.FORBIDDEN, "密码错误");
        }
        if (!row.enabled()) {
            throw fail(username, ResultCode.FORBIDDEN, "账号已被禁用");
        }

        UserInfo info = row.user().toInfo();
        session.login(info);  // 记住这个连接是谁
        OpLog.record(username, "LOGIN", "登录成功");
        return info;
    }

    private Empty logout(Session session, Empty req) {
        OpLog.record(session.user().username(), "LOGOUT", "退出登录");
        session.logout();
        return Empty.INSTANCE;
    }

    private UserInfo myProfile(Session session, Empty req) throws Exception {
        UserDao.UserRow row = Db.withConnection(conn -> UserDao.findById(conn, session.userId()));
        return row.user().toInfo();
    }

    /** 记一条失败日志，返回要抛出的异常。分发器捕获它后，把 reason 作为失败原因发给客户端。 */
    private static BizException fail(String username, ResultCode code, String reason) {
        OpLog.record(username, "LOGIN", "失败：" + reason);
        return new BizException(code, reason);
    }
}
