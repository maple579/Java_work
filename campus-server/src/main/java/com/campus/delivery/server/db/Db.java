package com.campus.delivery.server.db;

import com.campus.delivery.common.exception.BusinessException;
import com.campus.delivery.common.protocol.ErrorCode;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * HikariCP 数据源与事务边界。
 */
public final class Db {

    private static final Logger LOG = LoggerFactory.getLogger(Db.class);
    private static HikariDataSource dataSource;

    private Db() {
    }

    public static synchronized void init() {
        if (dataSource != null && !dataSource.isClosed()) {
            return;
        }
        Properties properties = loadConfig();
        String url = firstNonBlank(System.getProperty("db.url"), System.getenv("DB_URL"), properties.getProperty("db.url"));
        String username = firstNonBlank(System.getProperty("db.username"), System.getenv("DB_USERNAME"),
                properties.getProperty("db.username"));
        String password = System.getProperty("db.password");
        if (password == null) {
            password = System.getenv("DB_PASSWORD");
        }
        if (password == null) {
            password = properties.getProperty("db.password", "");
        }
        if (url == null || username == null) {
            throw new BusinessException(ErrorCode.DB_ERROR, "缺少数据库配置：请检查 db.properties");
        }

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password == null ? "" : password);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(1);
        config.setConnectionTimeout(5000);
        config.setPoolName("CampusDeliveryPool");
        dataSource = new HikariDataSource(config);
        LOG.info("数据库连接池已初始化：{}", url);
    }

    public static Connection getConnection() {
        init();
        try {
            return dataSource.getConnection();
        } catch (SQLException e) {
            throw new BusinessException(ErrorCode.DB_ERROR, "获取数据库连接失败: " + e.getMessage(), e);
        }
    }

    /**
     * 在同一连接上执行事务；业务异常原样抛出，其他异常回滚并转换为数据库错误。
     */
    public static <T> T inTransaction(SqlFunction<T> work) {
        init();
        try (Connection connection = dataSource.getConnection()) {
            boolean oldAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                T result = work.apply(connection);
                connection.commit();
                return result;
            } catch (RuntimeException e) {
                rollbackQuietly(connection);
                throw e;
            } catch (Exception e) {
                rollbackQuietly(connection);
                throw new BusinessException(ErrorCode.DB_ERROR, "数据库操作失败: " + e.getMessage(), e);
            } finally {
                connection.setAutoCommit(oldAutoCommit);
            }
        } catch (SQLException e) {
            throw new BusinessException(ErrorCode.DB_ERROR, "数据库操作失败: " + e.getMessage(), e);
        }
    }

    public static <T> T read(SqlFunction<T> work) {
        init();
        try (Connection connection = dataSource.getConnection()) {
            try {
                return work.apply(connection);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new BusinessException(ErrorCode.DB_ERROR, "数据库查询失败: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new BusinessException(ErrorCode.DB_ERROR, "数据库查询失败: " + e.getMessage(), e);
        }
    }

    public static synchronized void close() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }

    private static Properties loadConfig() {
        Properties properties = new Properties();
        try (InputStream in = Db.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
            return properties;
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.DB_ERROR, "读取 db.properties 失败: " + e.getMessage(), e);
        }
    }

    private static void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // 回滚失败不覆盖原始异常
        }
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
