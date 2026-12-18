package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.DeliveryRecord;
import com.campus.delivery.server.db.JdbcSupport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

/**
 * 配送记录 DAO 的 JDBC 实现。
 */
public class DeliveryRecordDaoJdbc implements DeliveryRecordDao {

    @Override
    public long insert(Connection connection, DeliveryRecord record) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO delivery_records (order_id, rider_id, claimed_at, delivery_fee) VALUES (?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, record.getOrderId());
            ps.setLong(2, record.getRiderId());
            JdbcSupport.setDateTime(ps, 3, record.getClaimedAt());
            ps.setBigDecimal(4, record.getDeliveryFee());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("创建配送记录失败，未返回主键");
    }

    @Override
    public Optional<DeliveryRecord> findByOrderId(Connection connection, long orderId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT id, order_id, rider_id, claimed_at, picked_up_at, delivered_at, delivery_fee "
                        + "FROM delivery_records WHERE order_id = ?")) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                DeliveryRecord record = new DeliveryRecord();
                record.setId(rs.getLong("id"));
                record.setOrderId(rs.getLong("order_id"));
                record.setRiderId(rs.getLong("rider_id"));
                record.setClaimedAt(JdbcSupport.getDateTime(rs, "claimed_at"));
                record.setPickedUpAt(JdbcSupport.getDateTime(rs, "picked_up_at"));
                record.setDeliveredAt(JdbcSupport.getDateTime(rs, "delivered_at"));
                record.setDeliveryFee(rs.getBigDecimal("delivery_fee"));
                return Optional.of(record);
            }
        }
    }

    @Override
    public int markPickedUp(Connection connection, long orderId, long riderId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE delivery_records SET picked_up_at = CURRENT_TIMESTAMP "
                        + "WHERE order_id = ? AND rider_id = ? AND picked_up_at IS NULL")) {
            ps.setLong(1, orderId);
            ps.setLong(2, riderId);
            return ps.executeUpdate();
        }
    }

    @Override
    public int markDelivered(Connection connection, long orderId, long riderId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE delivery_records SET delivered_at = CURRENT_TIMESTAMP "
                        + "WHERE order_id = ? AND rider_id = ? AND picked_up_at IS NOT NULL AND delivered_at IS NULL")) {
            ps.setLong(1, orderId);
            ps.setLong(2, riderId);
            return ps.executeUpdate();
        }
    }
}
