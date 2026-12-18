package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.User;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/**
 * 用户与账号数据访问接口。
 */
public interface UserDao {

    Optional<User> findByUsername(Connection connection, String username) throws SQLException;

    Optional<User> findById(Connection connection, long userId) throws SQLException;

    int subtractBalance(Connection connection, long userId, BigDecimal amount) throws SQLException;

    int addBalance(Connection connection, long userId, BigDecimal amount) throws SQLException;

    BigDecimal getBalance(Connection connection, long userId) throws SQLException;
}
