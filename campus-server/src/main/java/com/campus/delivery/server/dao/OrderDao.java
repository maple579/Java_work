package com.campus.delivery.server.dao;

import com.campus.delivery.common.dto.MerchantStats;
import com.campus.delivery.common.model.Order;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * 订单 DAO。所有状态变更都带条件的 UPDATE，服务层据此判断并发结果。
 */
public interface OrderDao {

    long insert(Connection connection, Order order) throws SQLException;

    Optional<Order> findById(Connection connection, long orderId) throws SQLException;

    Optional<Order> findByOrderNo(Connection connection, String orderNo) throws SQLException;

    List<Order> listByStudent(Connection connection, long studentId) throws SQLException;

    List<Order> listByMerchant(Connection connection, long merchantId) throws SQLException;

    List<Order> listAvailable(Connection connection) throws SQLException;

    List<Order> listActiveByRider(Connection connection, long riderId) throws SQLException;

    List<Order> listCompletedByRider(Connection connection, long riderId) throws SQLException;

    long countActiveByRider(Connection connection, long riderId) throws SQLException;

    int markPaid(Connection connection, long orderId, long studentId) throws SQLException;

    int markAccepted(Connection connection, long orderId, long merchantId) throws SQLException;

    int markRejected(Connection connection, long orderId, long merchantId) throws SQLException;

    int markPrepared(Connection connection, long orderId, long merchantId) throws SQLException;

    int markClaimed(Connection connection, long orderId, long riderId) throws SQLException;

    int markPickedUp(Connection connection, long orderId, long riderId) throws SQLException;

    int markDelivered(Connection connection, long orderId, long riderId) throws SQLException;

    int markCompleted(Connection connection, long orderId, long studentId) throws SQLException;

    int markCancelled(Connection connection, long orderId, long studentId) throws SQLException;

    MerchantStats merchantStats(Connection connection, long merchantId) throws SQLException;
}
