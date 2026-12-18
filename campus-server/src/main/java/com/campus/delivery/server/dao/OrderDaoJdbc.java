package com.campus.delivery.server.dao;

import com.campus.delivery.common.dto.MerchantStats;
import com.campus.delivery.common.enums.OrderStatus;
import com.campus.delivery.common.model.Order;
import com.campus.delivery.server.db.JdbcSupport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 订单 DAO 的 JDBC 实现。
 */
public class OrderDaoJdbc implements OrderDao {

    private static final String BASE_SELECT =
            "SELECT o.*, m.shop_name AS merchant_name, su.username AS student_name, ru.username AS rider_name "
                    + "FROM orders o "
                    + "JOIN merchants m ON o.merchant_id = m.id "
                    + "JOIN users su ON o.student_id = su.id "
                    + "LEFT JOIN riders r ON o.rider_id = r.id "
                    + "LEFT JOIN users ru ON r.user_id = ru.id ";

    @Override
    public long insert(Connection connection, Order order) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO orders (order_no, student_id, merchant_id, rider_id, address_contact, address_phone, "
                        + "address_detail, address_node_id, goods_amount, delivery_fee, total_amount, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, order.getOrderNo());
            ps.setLong(2, order.getStudentId());
            ps.setLong(3, order.getMerchantId());
            if (order.getRiderId() == null) {
                ps.setNull(4, Types.BIGINT);
            } else {
                ps.setLong(4, order.getRiderId());
            }
            ps.setString(5, order.getAddressContact());
            ps.setString(6, order.getAddressPhone());
            ps.setString(7, order.getAddressDetail());
            ps.setLong(8, order.getAddressNodeId());
            ps.setBigDecimal(9, order.getGoodsAmount());
            ps.setBigDecimal(10, order.getDeliveryFee());
            ps.setBigDecimal(11, order.getTotalAmount());
            ps.setString(12, order.getStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("创建订单失败，未返回主键");
    }

    @Override
    public Optional<Order> findById(Connection connection, long orderId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(BASE_SELECT + "WHERE o.id = ?")) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<Order> findByOrderNo(Connection connection, String orderNo) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(BASE_SELECT + "WHERE o.order_no = ?")) {
            ps.setString(1, orderNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Order> listByStudent(Connection connection, long studentId) throws SQLException {
        return queryList(connection, BASE_SELECT + "WHERE o.student_id = ? ORDER BY o.created_at DESC, o.id DESC",
                studentId);
    }

    @Override
    public List<Order> listByMerchant(Connection connection, long merchantId) throws SQLException {
        return queryList(connection, BASE_SELECT + "WHERE o.merchant_id = ? ORDER BY o.created_at DESC, o.id DESC",
                merchantId);
    }

    @Override
    public List<Order> listAvailable(Connection connection) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                BASE_SELECT + "WHERE o.status = ? AND o.rider_id IS NULL ORDER BY o.created_at ASC, o.id ASC")) {
            ps.setString(1, OrderStatus.PENDING_DELIVERY.name());
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    @Override
    public List<Order> listActiveByRider(Connection connection, long riderId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                BASE_SELECT + "WHERE o.rider_id = ? AND o.status IN (?, ?, ?) ORDER BY o.created_at DESC, o.id DESC")) {
            ps.setLong(1, riderId);
            ps.setString(2, OrderStatus.PENDING_PICKUP.name());
            ps.setString(3, OrderStatus.DELIVERING.name());
            ps.setString(4, OrderStatus.DELIVERED.name());
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    @Override
    public List<Order> listCompletedByRider(Connection connection, long riderId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                BASE_SELECT + "WHERE o.rider_id = ? AND o.status = ? ORDER BY o.completed_at DESC, o.id DESC")) {
            ps.setLong(1, riderId);
            ps.setString(2, OrderStatus.COMPLETED.name());
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    @Override
    public long countActiveByRider(Connection connection, long riderId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT COUNT(*) FROM orders WHERE rider_id = ? AND status IN (?, ?, ?)")) {
            ps.setLong(1, riderId);
            ps.setString(2, OrderStatus.PENDING_PICKUP.name());
            ps.setString(3, OrderStatus.DELIVERING.name());
            ps.setString(4, OrderStatus.DELIVERED.name());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    @Override
    public int markPaid(Connection connection, long orderId, long studentId) throws SQLException {
        return updateConditional(connection,
                "UPDATE orders SET status = ?, paid_at = CURRENT_TIMESTAMP WHERE id = ? AND student_id = ? AND status = ?",
                OrderStatus.PENDING_ACCEPT, orderId, studentId, OrderStatus.PENDING_PAYMENT);
    }

    @Override
    public int markAccepted(Connection connection, long orderId, long merchantId) throws SQLException {
        return updateConditional(connection,
                "UPDATE orders SET status = ?, accepted_at = CURRENT_TIMESTAMP "
                        + "WHERE id = ? AND merchant_id = ? AND status = ?",
                OrderStatus.PREPARING, orderId, merchantId, OrderStatus.PENDING_ACCEPT);
    }

    @Override
    public int markRejected(Connection connection, long orderId, long merchantId) throws SQLException {
        return updateConditional(connection,
                "UPDATE orders SET status = ? WHERE id = ? AND merchant_id = ? AND status = ?",
                OrderStatus.REFUNDED, orderId, merchantId, OrderStatus.PENDING_ACCEPT);
    }

    @Override
    public int markPrepared(Connection connection, long orderId, long merchantId) throws SQLException {
        return updateConditional(connection,
                "UPDATE orders SET status = ?, prepared_at = CURRENT_TIMESTAMP "
                        + "WHERE id = ? AND merchant_id = ? AND status = ?",
                OrderStatus.PENDING_DELIVERY, orderId, merchantId, OrderStatus.PREPARING);
    }

    @Override
    public int markClaimed(Connection connection, long orderId, long riderId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE orders SET rider_id = ?, status = ? "
                        + "WHERE id = ? AND rider_id IS NULL AND status = ?")) {
            ps.setLong(1, riderId);
            ps.setString(2, OrderStatus.PENDING_PICKUP.name());
            ps.setLong(3, orderId);
            ps.setString(4, OrderStatus.PENDING_DELIVERY.name());
            return ps.executeUpdate();
        }
    }

    @Override
    public int markPickedUp(Connection connection, long orderId, long riderId) throws SQLException {
        return updateConditional(connection,
                "UPDATE orders SET status = ? WHERE id = ? AND rider_id = ? AND status = ?",
                OrderStatus.DELIVERING, orderId, riderId, OrderStatus.PENDING_PICKUP);
    }

    @Override
    public int markDelivered(Connection connection, long orderId, long riderId) throws SQLException {
        return updateConditional(connection,
                "UPDATE orders SET status = ?, delivered_at = CURRENT_TIMESTAMP "
                        + "WHERE id = ? AND rider_id = ? AND status = ?",
                OrderStatus.DELIVERED, orderId, riderId, OrderStatus.DELIVERING);
    }

    @Override
    public int markCompleted(Connection connection, long orderId, long studentId) throws SQLException {
        return updateConditional(connection,
                "UPDATE orders SET status = ?, completed_at = CURRENT_TIMESTAMP "
                        + "WHERE id = ? AND student_id = ? AND status = ?",
                OrderStatus.COMPLETED, orderId, studentId, OrderStatus.DELIVERED);
    }

    @Override
    public int markCancelled(Connection connection, long orderId, long studentId) throws SQLException {
        return updateConditional(connection,
                "UPDATE orders SET status = ? WHERE id = ? AND student_id = ? AND status = ?",
                OrderStatus.CANCELLED, orderId, studentId, OrderStatus.PENDING_PAYMENT);
    }

    @Override
    public MerchantStats merchantStats(Connection connection, long merchantId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT COUNT(*) AS cnt, COALESCE(SUM(goods_amount), 0) AS turnover, "
                        + "COALESCE(SUM(total_amount), 0) AS total FROM orders WHERE merchant_id = ? AND status = ?")) {
            ps.setLong(1, merchantId);
            ps.setString(2, OrderStatus.COMPLETED.name());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new MerchantStats(rs.getLong("cnt"), rs.getBigDecimal("turnover"),
                        rs.getBigDecimal("total"));
            }
        }
    }

    private int updateConditional(Connection connection, String sql, OrderStatus next,
                                  long orderId, long actorId, OrderStatus expected) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, next.name());
            ps.setLong(2, orderId);
            ps.setLong(3, actorId);
            ps.setString(4, expected.name());
            return ps.executeUpdate();
        }
    }

    private List<Order> queryList(Connection connection, String sql, long id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        }
    }

    private List<Order> mapAll(ResultSet rs) throws SQLException {
        List<Order> orders = new ArrayList<>();
        while (rs.next()) {
            orders.add(mapRow(rs));
        }
        return orders;
    }

    private Order mapRow(ResultSet rs) throws SQLException {
        Order order = new Order();
        order.setId(rs.getLong("id"));
        order.setOrderNo(rs.getString("order_no"));
        order.setStudentId(rs.getLong("student_id"));
        order.setMerchantId(rs.getLong("merchant_id"));
        long riderId = rs.getLong("rider_id");
        order.setRiderId(rs.wasNull() ? null : riderId);
        order.setAddressContact(rs.getString("address_contact"));
        order.setAddressPhone(rs.getString("address_phone"));
        order.setAddressDetail(rs.getString("address_detail"));
        order.setAddressNodeId(rs.getLong("address_node_id"));
        order.setGoodsAmount(rs.getBigDecimal("goods_amount"));
        order.setDeliveryFee(rs.getBigDecimal("delivery_fee"));
        order.setTotalAmount(rs.getBigDecimal("total_amount"));
        order.setStatus(OrderStatus.valueOf(rs.getString("status")));
        order.setCreatedAt(JdbcSupport.getDateTime(rs, "created_at"));
        order.setPaidAt(JdbcSupport.getDateTime(rs, "paid_at"));
        order.setAcceptedAt(JdbcSupport.getDateTime(rs, "accepted_at"));
        order.setPreparedAt(JdbcSupport.getDateTime(rs, "prepared_at"));
        order.setDeliveredAt(JdbcSupport.getDateTime(rs, "delivered_at"));
        order.setCompletedAt(JdbcSupport.getDateTime(rs, "completed_at"));
        order.setMerchantName(rs.getString("merchant_name"));
        order.setStudentName(rs.getString("student_name"));
        order.setRiderName(rs.getString("rider_name"));
        return order;
    }
}
