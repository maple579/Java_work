package com.campus.server.student;

import com.campus.common.dto.CartLine;
import com.campus.common.dto.PlaceOrderReq;
import com.campus.common.model.Order;
import com.campus.common.model.OrderItem;
import com.campus.common.model.Product;
import com.campus.common.path.PathFinder;
import com.campus.common.protocol.ResultCode;
import com.campus.server.core.BizException;
import com.campus.server.db.Db;
import com.campus.server.db.OrderReader;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** 一个 Payment 对象处理一次下单。Db.inTransaction 负责提交和回滚。 */
class Payment implements Db.SqlWork<Order> {
    private final long studentId;
    private final PlaceOrderReq request;
    private final PathFinder routes;
    private final Map<Long, Product> checkedMenu;

    Payment(long studentId, PlaceOrderReq request, PathFinder routes, Map<Long, Product> checkedMenu) {
        this.studentId = studentId;
        this.request = request;
        this.routes = routes;
        this.checkedMenu = checkedMenu;
    }

    @Override
    public Order run(Connection conn) throws SQLException {
        TreeMap<Long, Integer> cart = readCart();
        checkDestination(conn);

        List<OrderItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (long productId : cart.keySet()) {
            OrderItem item = takeProduct(conn, productId, cart.get(productId));
            items.add(item);
            total = total.add(item.subtotal());
        }

        pay(conn, total);
        long orderId = insertOrder(conn, total);
        insertItems(conn, orderId, items);
        return OrderReader.findById(conn, orderId);
    }

    // 每件商品在购物车里只有一行。按编号从小到大扣库存，避免两个订单以相反顺序加锁。
    private TreeMap<Long, Integer> readCart() {
        if (request.lines() == null || request.lines().isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST, "购物车为空");
        }
        TreeMap<Long, Integer> cart = new TreeMap<>();
        for (CartLine line : request.lines()) {
            if (line == null || line.quantity() <= 0) {
                throw new BizException(ResultCode.BAD_REQUEST, "商品数量必须为正数");
            }
            if (cart.containsKey(line.productId())) {
                throw new BizException(ResultCode.BAD_REQUEST, "请合并同一种商品的数量");
            }
            cart.put(line.productId(), line.quantity());
        }
        return cart;
    }

    private void checkDestination(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT pickup_node_id FROM shops WHERE id = ?")) {
            ps.setLong(1, request.shopId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new BizException(ResultCode.BAD_REQUEST, "店铺不存在");
                }
                if (!routes.shortestPath(rs.getInt("pickup_node_id"), request.destNodeId()).reachable()) {
                    throw new BizException(ResultCode.BAD_REQUEST, "从该店铺无法到达收货地点，请选择其他地点");
                }
            }
        }
    }

    private OrderItem takeProduct(Connection conn, long productId, int quantity) throws SQLException {
        // FOR UPDATE 锁住这一行。另一笔订单要等到本次提交或回滚后，才能读取并扣减库存。
        String sql = """
                SELECT name, price, stock FROM products
                WHERE id = ? AND shop_id = ? AND on_sale = 1 FOR UPDATE
                """;
        OrderItem item;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, productId);
            ps.setLong(2, request.shopId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new BizException(ResultCode.BAD_REQUEST, "商品已下架或不属于这家店");
                }
                String name = rs.getString("name");
                BigDecimal price = rs.getBigDecimal("price");
                // 锁住商品后再核价，避免客户端刷新菜单到正式支付之间发生改价。
                if (checkedMenu != null) {
                    Product shown = checkedMenu.get(productId);
                    if (shown == null || !shown.name().equals(name) || shown.price().compareTo(price) != 0) {
                        throw new BizException(ResultCode.INVALID_STATE, "商品已变动，请核对购物车后再支付");
                    }
                }
                if (rs.getInt("stock") < quantity) {
                    throw new BizException(ResultCode.OUT_OF_STOCK, name + "库存不足");
                }
                item = new OrderItem(productId, name, price, quantity);
            }
        }
        try (PreparedStatement ps = conn.prepareStatement("UPDATE products SET stock = stock - ? WHERE id = ?")) {
            ps.setInt(1, quantity);
            ps.setLong(2, productId);
            ps.executeUpdate();
        }
        return item;
    }

    private void pay(Connection conn, BigDecimal total) throws SQLException {
        String sql = "UPDATE users SET balance = balance - ? WHERE id = ? AND balance >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, total);
            ps.setLong(2, studentId);
            ps.setBigDecimal(3, total);
            if (ps.executeUpdate() == 0) {
                throw new BizException(ResultCode.INSUFFICIENT_BALANCE, "余额不足");
            }
        }
    }

    private long insertOrder(Connection conn, BigDecimal total) throws SQLException {
        String sql = """
                INSERT INTO orders (order_no, student_id, shop_id, dest_node_id, total_amount, status)
                VALUES (?, ?, ?, ?, ?, 'WAITING_ACCEPT')
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, UUID.randomUUID().toString().replace("-", ""));
            ps.setLong(2, studentId);
            ps.setLong(3, request.shopId());
            ps.setInt(4, request.destNodeId());
            ps.setBigDecimal(5, total);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private void insertItems(Connection conn, long orderId, List<OrderItem> items) throws SQLException {
        String sql = """
                INSERT INTO order_items (order_id, product_id, product_name, unit_price, quantity)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (OrderItem item : items) {
                ps.setLong(1, orderId);
                ps.setLong(2, item.productId());
                ps.setString(3, item.productName());
                ps.setBigDecimal(4, item.unitPrice());
                ps.setInt(5, item.quantity());
                ps.executeUpdate();
            }
        }
    }
}
