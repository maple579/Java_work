package com.campus.server.db;

import com.campus.common.model.Order;
import com.campus.common.model.OrderItem;
import com.campus.common.model.OrderStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 读取订单（含明细）的公共方法，所有人共用，保证返回的 Order 结构一致。
 * 写订单的 SQL 由各业务负责人自己写。
 */
public final class OrderReader {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String SELECT = """
            SELECT o.id, o.order_no, o.student_id, o.shop_id, s.name AS shop_name, o.rider_id,
                   s.pickup_node_id, o.dest_node_id, n.name AS dest_node_name,
                   o.total_amount, o.status, o.created_at
            FROM orders o
            JOIN shops s ON s.id = o.shop_id
            JOIN map_nodes n ON n.id = o.dest_node_id
            """;

    private OrderReader() {
    }

    /** 按订单编号读取；不存在返回 null。 */
    public static Order findById(Connection conn, long orderId) throws SQLException {
        List<Order> list = findWhere(conn, "o.id = ?", orderId);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * 按条件读取，按编号倒序。
     * 例：findWhere(conn, "o.student_id = ?", studentId)
     *     findWhere(conn, "o.status = ? AND o.rider_id IS NULL", "WAITING_DELIVERY")
     *     findWhere(conn, "1 = 1")
     */
    public static List<Order> findWhere(Connection conn, String where, Object... params) throws SQLException {
        List<Order> result = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(SELECT + " WHERE " + where + " ORDER BY o.id DESC")) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long id = rs.getLong("id");
                    long riderId = rs.getLong("rider_id");
                    Long rider = rs.wasNull() ? null : riderId;
                    Timestamp created = rs.getTimestamp("created_at");
                    result.add(new Order(
                            id,
                            rs.getString("order_no"),
                            rs.getLong("student_id"),
                            rs.getLong("shop_id"),
                            rs.getString("shop_name"),
                            rider,
                            rs.getInt("pickup_node_id"),
                            rs.getInt("dest_node_id"),
                            rs.getString("dest_node_name"),
                            rs.getBigDecimal("total_amount"),
                            OrderStatus.valueOf(rs.getString("status")),
                            created == null ? null : created.toLocalDateTime().format(FMT),
                            readItems(conn, id)));
                }
            }
        }
        return result;
    }

    private static List<OrderItem> readItems(Connection conn, long orderId) throws SQLException {
        List<OrderItem> items = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT product_id, product_name, unit_price, quantity FROM order_items WHERE order_id = ? ORDER BY id")) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(new OrderItem(rs.getLong("product_id"), rs.getString("product_name"),
                            rs.getBigDecimal("unit_price"), rs.getInt("quantity")));
                }
            }
        }
        return items;
    }
}
