package com.campus.delivery.server.service;

import com.campus.delivery.common.dto.UserProfile;
import com.campus.delivery.common.exception.BusinessException;
import com.campus.delivery.common.model.User;
import com.campus.delivery.common.protocol.ErrorCode;
import com.campus.delivery.common.util.PasswordUtil;
import com.campus.delivery.server.dao.UserDao;
import com.campus.delivery.server.dao.UserDaoJdbc;
import com.campus.delivery.server.db.Db;

/**
 * 登录与当前用户资料。
 */
public class AuthService {

    private final UserDao userDao = new UserDaoJdbc();

    public UserProfile login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new BusinessException(ErrorCode.AUTH_FAILED, "请输入用户名和密码");
        }
        User user = Db.read(connection -> userDao.findByUsername(connection, username.trim()))
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_FAILED));
        if (!user.isEnabled()) {
            throw new BusinessException(ErrorCode.ACCOUNT_DISABLED);
        }
        if (!PasswordUtil.verify(password, user.getSalt(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.AUTH_FAILED);
        }
        return UserProfile.from(user);
    }

    public UserProfile me(long userId) {
        User user = Db.read(connection -> userDao.findById(connection, userId))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "用户不存在"));
        return UserProfile.from(user);
    }
}
