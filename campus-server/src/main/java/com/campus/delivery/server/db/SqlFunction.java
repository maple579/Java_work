package com.campus.delivery.server.db;

import java.sql.Connection;

/**
 * 数据库事务/查询回调。
 */
@FunctionalInterface
public interface SqlFunction<T> {

    T apply(Connection connection) throws Exception;
}
