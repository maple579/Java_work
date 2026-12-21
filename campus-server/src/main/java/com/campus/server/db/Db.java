package com.campus.server.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** 普通查询可直接打开连接，多步写操作统一由 inTransaction 提交或回滚。 */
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
