package com.campus.server.student;

import com.campus.common.dto.Empty;
import com.campus.common.dto.IdReq;
import com.campus.common.dto.MapData;
import com.campus.common.dto.PlaceOrderReq;
import com.campus.common.dto.UserInfo;
import com.campus.common.model.Order;
import com.campus.common.model.Product;
import com.campus.common.model.Shop;
import com.campus.common.path.PathFinders;
import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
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
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** 学生发来的五种请求。学生编号一律从登录会话中取。 */
public class StudentModule implements HandlerModule {
    // 一个连接只保留最后一次返回的菜单。弱键让断开连接的会话可以被回收。
    private record Menu(UserInfo login, Map<Long, Product> products) {}
    private final Map<Session, Menu> menus = Collections.synchronizedMap(new WeakHashMap<>());
    private HandlerRegistry registry;

    @Override
    public void register(HandlerRegistry registry) {
        this.registry = registry;
        // this::listShops 表示收到 LIST_SHOPS 时调用下面的 listShops 方法。
        registry.register(MessageType.LIST_SHOPS, this::listShops);
        registry.register(MessageType.LIST_PRODUCTS, this::listProducts);
        registry.register(MessageType.PLACE_ORDER, this::placeOrder);
        registry.register(MessageType.MY_ORDERS, this::myOrders);
        registry.register(MessageType.CONFIRM_RECEIPT, this::confirmReceipt);
    }

    private List<Shop> listShops(Session session, Empty request) throws SQLException {
        List<Shop> shops = new ArrayList<>();
        String sql = "SELECT id, owner_id, name, pickup_node_id FROM shops ORDER BY id";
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
                SELECT id, name, price, stock, image_file FROM products
                WHERE shop_id = ? AND on_sale = 1 ORDER BY id
                """;
        try (Connection conn = Db.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, request.id());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(new Product(rs.getLong("id"), request.id(), rs.getString("name"),
                            rs.getBigDecimal("price"), rs.getInt("stock"), true, rs.getString("image_file")));
                }
            }
        }
        Map<Long, Product> byId = new HashMap<>();
        for (Product product : products) {
            byId.put(product.id(), product);
        }
        menus.put(session, new Menu(session.user(), byId));
        return products;
    }

    private Order placeOrder(Session session, PlaceOrderReq request) throws SQLException {
        // 复用地图模块，与客户端使用同一套路网和最短路径算法。
        Message reply = registry.dispatch(session, Message.request("route", MessageType.GET_MAP, null));
        if (!reply.isOk()) {
            throw new BizException(reply.code(), "暂时无法核对配送路线，请稍后重试");
        }
        MapData map = Json.fromTree(reply.data(), MapData.class);
        Menu menu = menus.get(session);
        // 重新登录会创建新的 UserInfo。没有查过菜单的直接下单请求仍按数据库现价结算。
        Map<Long, Product> checked = menu != null && menu.login() == session.user() ? menu.products() : null;
        Order order = Db.inTransaction(new Payment(session.userId(), request, PathFinders.create(map), checked));
        OpLog.record(session.user().username(), "PLACE_ORDER", "订单 " + order.orderNo() + " 金额 " + order.totalAmount());
        Push.orderUpdated(order);
        return order;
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
        Order order;
        try (Connection conn = Db.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, request.id());
            ps.setLong(2, session.userId());
            int changed = ps.executeUpdate();
            order = OrderReader.findById(conn, request.id());
            if (order == null) {
                throw new BizException(ResultCode.NOT_FOUND, "订单不存在");
            }
            if (order.studentId() != session.userId()) {
                throw new BizException(ResultCode.FORBIDDEN, "只能确认自己的订单");
            }
            if (changed == 0) {
                throw new BizException(ResultCode.INVALID_STATE, "只有已送达的订单可以确认收货");
            }
        }
        OpLog.record(session.user().username(), "CONFIRM_RECEIPT", "订单 " + order.orderNo());
        Push.orderUpdated(order);
        return order;
    }
}
