package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.DeliveryRecord;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/**
 * 配送记录 DAO。
 */
public interface DeliveryRecordDao {

    long insert(Connection connection, DeliveryRecord record) throws SQLException;

    Optional<DeliveryRecord> findByOrderId(Connection connection, long orderId) throws SQLException;

    int markPickedUp(Connection connection, long orderId, long riderId) throws SQLException;

    int markDelivered(Connection connection, long orderId, long riderId) throws SQLException;
}
