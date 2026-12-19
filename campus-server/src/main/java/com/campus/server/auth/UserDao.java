package com.campus.server.auth;

import com.campus.common.model.Role;
import com.campus.common.model.User;
import com.campus.server.db.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** 读取 users 表。 */
public final class UserDao {

    // 旧版初始化脚本中五个演示用户共用的口令摘要，保留关联数据但停用旧凭据。
    public static final String RETIRED_HASH = "8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92";

    static void upgradePassword(long id, String oldHash, String newHash) throws SQLException {
        Db.withConnection(conn -> {
            try (var ps = conn.prepareStatement("UPDATE users SET password_hash = ? WHERE id = ? AND password_hash = ?")) {
                ps.setString(1, newHash);
                ps.setLong(2, id);
                ps.setString(3, oldHash);
                return ps.executeUpdate();
            }
        });
    }

    /** 数据库里的一行用户记录。record 相当于 Python 的 dataclass，自动生成构造函数和取值方法。 */
    public record UserRow(User user, String passwordHash, boolean enabled) {
    }

    // 旧库可能保留已下线角色的记录，禁止这些账号建立新会话。
    private static final String ACTIVE_ROLES = "SELECT * FROM users WHERE role IN ('STUDENT','MERCHANT','RIDER') AND ";

    /** 按账号查找，找不到返回 null。 */
    public static UserRow findByUsername(Connection conn, String username) throws SQLException {
        return find(conn, ACTIVE_ROLES + "username = ?", username);
    }

    /** 按编号查找，找不到返回 null。 */
    public static UserRow findById(Connection conn, long id) throws SQLException {
        return find(conn, ACTIVE_ROLES + "id = ?", id);
    }

    private static UserRow find(Connection conn, String sql, Object param) throws SQLException {
        // try (...) 会在结束时自动关闭资源，类似 Python 的 with
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, param);  // 填入第 1 个 ?，防止 SQL 注入
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                return null;
            }
            // 按角色创建对应的子类：Student / Merchant / Rider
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
