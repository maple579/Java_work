package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.OrderItem;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * 订单明细 DAO。
 */
public interface OrderItemDao {

    long insert(Connection connection, OrderItem item) throws SQLException;

    List<OrderItem> findByOrderId(Connection connection, long orderId) throws SQLException;
}
