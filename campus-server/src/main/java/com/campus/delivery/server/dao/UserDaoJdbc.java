package com.campus.delivery.server.dao;

import com.campus.delivery.common.enums.AccountStatus;
import com.campus.delivery.common.enums.Role;
import com.campus.delivery.common.model.Admin;
import com.campus.delivery.common.model.Merchant;
import com.campus.delivery.common.model.Rider;
import com.campus.delivery.common.model.Student;
import com.campus.delivery.common.model.User;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * 用户 DAO 的 JDBC 实现。按角色读取对应子类及商家/骑手资料。
 */
public class UserDaoJdbc implements UserDao {

    private static final String BASE_SELECT =
            "SELECT id, username, password_hash, salt, role, status, balance FROM users ";

    @Override
    public Optional<User> findByUsername(Connection connection, String username) throws SQLException {
        return queryOne(connection, BASE_SELECT + "WHERE username = ?", username);
    }

    @Override
    public Optional<User> findById(Connection connection, long userId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(BASE_SELECT + "WHERE id = ?")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapUser(connection, rs)) : Optional.empty();
            }
        }
    }

    @Override
    public int subtractBalance(Connection connection, long userId, BigDecimal amount) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE users SET balance = balance - ? WHERE id = ? AND balance >= ?")) {
            ps.setBigDecimal(1, amount);
            ps.setLong(2, userId);
            ps.setBigDecimal(3, amount);
            return ps.executeUpdate();
        }
    }

    @Override
    public int addBalance(Connection connection, long userId, BigDecimal amount) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE users SET balance = balance + ? WHERE id = ?")) {
            ps.setBigDecimal(1, amount);
            ps.setLong(2, userId);
            return ps.executeUpdate();
        }
    }

    @Override
    public BigDecimal getBalance(Connection connection, long userId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT balance FROM users WHERE id = ?")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("用户不存在: " + userId);
                }
                return rs.getBigDecimal(1);
            }
        }
    }

    private Optional<User> queryOne(Connection connection, String sql, String username) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapUser(connection, rs)) : Optional.empty();
            }
        }
    }

    private User mapUser(Connection connection, ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        String username = rs.getString("username");
        String passwordHash = rs.getString("password_hash");
        String salt = rs.getString("salt");
        Role role = Role.valueOf(rs.getString("role"));
        AccountStatus status = AccountStatus.valueOf(rs.getString("status"));
        BigDecimal balance = rs.getBigDecimal("balance");

        return switch (role) {
            case STUDENT -> new Student(id, username, passwordHash, salt, status, balance);
            case ADMIN -> new Admin(id, username, passwordHash, salt, status, balance);
            case MERCHANT -> {
                try (PreparedStatement ps = connection.prepareStatement(
                        "SELECT id, shop_name, pickup_node_id, is_open FROM merchants WHERE user_id = ?")) {
                    ps.setLong(1, id);
                    try (ResultSet profile = ps.executeQuery()) {
                        if (!profile.next()) {
                            throw new SQLException("商家资料不存在: " + username);
                        }
                        yield new Merchant(id, username, passwordHash, salt, status, balance,
                                profile.getLong("id"), profile.getString("shop_name"),
                                profile.getLong("pickup_node_id"), profile.getBoolean("is_open"));
                    }
                }
            }
            case RIDER -> {
                try (PreparedStatement ps = connection.prepareStatement(
                        "SELECT id, online FROM riders WHERE user_id = ?")) {
                    ps.setLong(1, id);
                    try (ResultSet profile = ps.executeQuery()) {
                        if (!profile.next()) {
                            throw new SQLException("骑手资料不存在: " + username);
                        }
                        yield new Rider(id, username, passwordHash, salt, status, balance,
                                profile.getLong("id"), profile.getBoolean("online"));
                    }
                }
            }
        };
    }
}
