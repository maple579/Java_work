package com.campus.server.auth;

import com.campus.common.model.Role;
import com.campus.common.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** 读取 users 表。 */
public final class UserDao {

    /** 数据库里的一行用户记录。record 相当于 Python 的 dataclass，自动生成构造函数和取值方法。 */
    public record UserRow(User user, String passwordHash, boolean enabled) {
    }

    /** 按账号查找，找不到返回 null。 */
    public static UserRow findByUsername(Connection conn, String username) throws SQLException {
        return find(conn, "SELECT * FROM users WHERE username = ?", username);
    }

    /** 按编号查找，找不到返回 null。 */
    public static UserRow findById(Connection conn, long id) throws SQLException {
        return find(conn, "SELECT * FROM users WHERE id = ?", id);
    }

    private static UserRow find(Connection conn, String sql, Object param) throws SQLException {
        // try (...) 会在结束时自动关闭资源，类似 Python 的 with
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, param);  // 填入第 1 个 ?，防止 SQL 注入
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                return null;
            }
            // 按角色创建对应的子类：Student / Merchant / Rider / Admin
            User user = User.of(
                    Role.valueOf(rs.getString("role")),
                    rs.getLong("id"),
                    rs.getString("username"),
                    rs.getString("display_name"),
                    rs.getBigDecimal("balance"));
            return new UserRow(user, rs.getString("password_hash"), rs.getBoolean("enabled"));
        }
    }
}
