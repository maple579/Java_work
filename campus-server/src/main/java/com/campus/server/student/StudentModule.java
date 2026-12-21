package com.campus.server.student;

import com.campus.common.dto.Requests.Empty;
import com.campus.common.dto.Requests.IdReq;
import com.campus.common.dto.Requests.PlaceOrderReq;
import com.campus.common.dto.Requests.RechargeReq;
import com.campus.common.dto.UserInfo;
import com.campus.common.model.Order;
import com.campus.common.model.Product;
import com.campus.common.model.Shop;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import com.campus.server.auth.UserDao;
import com.campus.server.core.BizException;
import com.campus.server.core.HandlerModule;
import com.campus.server.core.HandlerRegistry;
import com.campus.server.core.Push;
import com.campus.server.core.Session;
import com.campus.server.db.Db;
import com.campus.server.db.OrderReader;
import com.campus.server.log.OpLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** 学生端请求。学生编号一律从登录会话中取。 */
public class StudentModule implements HandlerModule {
    // 保留历史订单的店铺外键，停用账号的店铺不再接收新订单。
    static final String OPEN_SHOPS = """
            SELECT s.* FROM shops s JOIN users u ON s.owner_id = u.id
            WHERE u.enabled = 1 AND NOT (u.id <= 5 AND u.password_hash = '%s')
            """.formatted(UserDao.RETIRED_HASH);

    @Override
    public void register(HandlerRegistry registry) {
        // this::listShops 表示收到 LIST_SHOPS 时调用下面的 listShops 方法。
        registry.register(MessageType.LIST_SHOPS, this::listShops);
        registry.register(MessageType.LIST_PRODUCTS, this::listProducts);
        registry.register(MessageType.PLACE_ORDER, this::placeOrder);
        registry.register(MessageType.RECHARGE, this::recharge);
        registry.register(MessageType.MY_ORDERS, this::myOrders);
        registry.register(MessageType.CONFIRM_RECEIPT, this::confirmReceipt);
    }

    private List<Shop> listShops(Session session, Empty request) throws SQLException {
        List<Shop> shops = new ArrayList<>();
        String sql = OPEN_SHOPS + " ORDER BY s.id";
        try (Connection conn = Db.open();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                shops.add(new Shop(rs.getLong("id"), rs.getLong("owner_id"),
                        rs.getString("name"), rs.getInt("pickup_node_id")));
            }
        }
        return shops;
    }

    private List<Product> listProducts(Session session, IdReq request) throws SQLException {
        List<Product> products = new ArrayList<>();
        String sql = """
                SELECT p.id, p.name, p.price, p.stock FROM products p
                JOIN (%s) s ON s.id = p.shop_id
                WHERE p.shop_id = ? AND p.on_sale = 1 ORDER BY p.id
                """.formatted(OPEN_SHOPS);
        try (Connection conn = Db.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, request.id());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(new Product(rs.getLong("id"), request.id(), rs.getString("name"),
                            rs.getBigDecimal("price"), rs.getInt("stock"), true));
                }
            }
        }
        return products;
    }

    private Order placeOrder(Session session, PlaceOrderReq request) throws SQLException {
        Order order = Db.inTransaction(new Payment(session.userId(), request));
        Push.orderUpdated(order);
        return order;
    }

    private UserInfo recharge(Session session, RechargeReq request) throws SQLException {
        if (!request.valid()) {
            throw new BizException(ResultCode.BAD_REQUEST, "充值金额须为正数，最多两位小数，且不能超过余额上限");
        }
        long id = session.userId();
        UserInfo updated = Db.inTransaction(conn -> {
            String sql = """
                    UPDATE users SET balance = balance + ?
                    WHERE id = ? AND role = 'STUDENT' AND enabled = 1 AND balance <= ?
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setBigDecimal(1, request.amount());
                ps.setLong(2, id);
                ps.setBigDecimal(3, RechargeReq.MAX_BALANCE.subtract(request.amount()));
                if (ps.executeUpdate() != 1) {
                    throw new BizException(ResultCode.BAD_REQUEST, "账户不可用或充值后余额超出上限");
                }
            }
            UserInfo user = UserDao.findById(conn, id).user().toInfo();
            checkRefundLimit(conn, user);
            return user;
        });
        OpLog.record(updated.username(), "RECHARGE", "虚拟充值 " + request.amount().toPlainString() + " 元");
        return updated;
    }

    private void checkRefundLimit(Connection conn, UserInfo user) throws SQLException {
        // 待接单的订单仍可能全额退款，余额字段需留出退款空间。
        String pending = """
                SELECT COALESCE(SUM(total_amount), 0) FROM orders
                WHERE student_id = ? AND status = 'WAITING_ACCEPT'
                """;
        try (PreparedStatement ps = conn.prepareStatement(pending)) {
            ps.setLong(1, user.id());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (user.balance().add(rs.getBigDecimal(1)).compareTo(RechargeReq.MAX_BALANCE) > 0) {
                    throw new BizException(ResultCode.BAD_REQUEST, "余额与待接单金额之和超出上限，请减少充值金额");
                }
            }
        }
    }

    private List<Order> myOrders(Session session, Empty request) throws SQLException {
        try (Connection conn = Db.open()) {
            return OrderReader.findWhere(conn, "o.student_id = ?", session.userId());
        }
    }

    private Order confirmReceipt(Session session, IdReq request) throws SQLException {
        String sql = """
                UPDATE orders SET status = 'COMPLETED'
                WHERE id = ? AND student_id = ? AND status = 'DELIVERED'
                """;
        Order order = Db.inTransaction(conn -> {
            int changed;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, request.id());
                ps.setLong(2, session.userId());
                changed = ps.executeUpdate();
            }
            Order current = OrderReader.findById(conn, request.id());
            if (current == null) throw new BizException(ResultCode.NOT_FOUND, "订单不存在");
            if (current.studentId() != session.userId()) {
                throw new BizException(ResultCode.FORBIDDEN, "只能确认自己的订单");
            }
            if (changed == 0) {
                throw new BizException(ResultCode.INVALID_STATE, "只有已送达的订单可以确认收货");
            }
            return current;
        });
        Push.orderUpdated(order);
        return order;
    }
}
