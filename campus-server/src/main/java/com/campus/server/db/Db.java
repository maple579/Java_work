package com.campus.server.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * 数据库访问入口。所有 SQL 都用 PreparedStatement。
 * <p>
 * 连接参数默认连本机 campus_delivery 库、用户 root。各人密码不同，用环境变量覆盖，不要写进代码：
 * CAMPUS_DB_URL、CAMPUS_DB_USER、CAMPUS_DB_PASSWORD。
 *
 * <pre>
 * // 普通查询（自动提交）
 * List&lt;Shop&gt; shops = Db.withConnection(conn -&gt; shopDao.findAll(conn));
 *
 * // 多条 SQL 必须一起成功：抛出任何异常（包括 BizException）都会整体回滚
 * Order order = Db.inTransaction(conn -&gt; { ...扣余额...扣库存...写订单...; return ...; });
 * </pre>
 */
public final class Db {
    private static final String URL = env("CAMPUS_DB_URL",
            "jdbc:mysql://127.0.0.1:3306/campus_delivery?useUnicode=true&characterEncoding=utf8"
                    + "&serverTimezone=Asia/Shanghai");
    private static final String USER = env("CAMPUS_DB_USER", "root");
    private static final String PASSWORD = env("CAMPUS_DB_PASSWORD", "");

    private Db() {
    }

    @FunctionalInterface
    public interface SqlWork<T> {
        T run(Connection conn) throws SQLException;
    }

    public static Connection open() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static <T> T withConnection(SqlWork<T> work) throws SQLException {
        try (Connection conn = open()) {
            return work.run(conn);
        }
    }

    public static <T> T inTransaction(SqlWork<T> work) throws SQLException {
        try (Connection conn = open()) {
            conn.setAutoCommit(false);
            try {
                T result = work.run(conn);
                conn.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    private static String env(String name, String defaultValue) {
        String v = System.getenv(name);
        return v == null || v.isBlank() ? defaultValue : v;
    }
}
