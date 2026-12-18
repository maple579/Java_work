package com.campus.server.merchant;

import com.campus.common.dto.Empty;
import com.campus.common.dto.IdReq;
import com.campus.common.dto.SaveProductReq;
import com.campus.common.model.Order;
import com.campus.common.model.OrderItem;
import com.campus.common.model.OrderStatus;
import com.campus.common.model.Product;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import com.campus.server.core.*;
import com.campus.server.db.Db;
import com.campus.server.db.OrderReader;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** 商家商品和订单业务，使用统一的 shops、products、orders 表。 */
public class MerchantModule implements HandlerModule {
    @Override
    public void register(HandlerRegistry registry) {
        registry.register(MessageType.MY_SHOP_PRODUCTS, (Session s, Empty req) -> products(s));
        registry.register(MessageType.SAVE_PRODUCT, this::saveProduct);
        registry.register(MessageType.SHOP_ORDERS, (Session s, Empty req) -> orders(s));
        registry.register(MessageType.ACCEPT_ORDER, (Session s, IdReq req) ->
                change(s, req.id(), OrderStatus.WAITING_ACCEPT, OrderStatus.COOKING));
        registry.register(MessageType.REJECT_ORDER, (Session s, IdReq req) ->
                change(s, req.id(), OrderStatus.WAITING_ACCEPT, OrderStatus.REFUNDED));
        registry.register(MessageType.FINISH_COOKING, (Session s, IdReq req) ->
                change(s, req.id(), OrderStatus.COOKING, OrderStatus.WAITING_DELIVERY));
    }

    private long shopId(Connection conn, Session session) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM shops WHERE owner_id = ?")) {
            ps.setLong(1, session.userId());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        throw new BizException(ResultCode.NOT_FOUND, "当前账号没有店铺");
    }

    private List<Product> products(Session session) throws SQLException {
        return Db.withConnection(conn -> {
            List<Product> result = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM products WHERE shop_id = ? ORDER BY id")) {
                ps.setLong(1, shopId(conn, session));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) result.add(readProduct(rs));
                }
            }
            return result;
        });
    }

    private Product readProduct(ResultSet rs) throws SQLException {
        return new Product(rs.getLong("id"), rs.getLong("shop_id"), rs.getString("name"),
                rs.getBigDecimal("price"), rs.getInt("stock"), rs.getBoolean("on_sale"), rs.getString("image_file"));
    }

    private Product findProduct(Connection conn, long id, long shop) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM products WHERE id = ? AND shop_id = ?")) {
            ps.setLong(1, id);
            ps.setLong(2, shop);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return readProduct(rs);
            }
        }
        throw new BizException(ResultCode.FORBIDDEN, "商品不存在或不属于本店");
    }

    private void bindProduct(PreparedStatement ps, SaveProductReq req) throws SQLException {
        ps.setString(1, req.name().trim());
        ps.setBigDecimal(2, req.price());
        ps.setInt(3, req.stock());
        ps.setBoolean(4, req.onSale());
        ps.setString(5, req.imageFile());
    }

    private Product saveProduct(Session session, SaveProductReq req) throws SQLException {
        if (req.name() == null || req.name().isBlank() || req.name().trim().length() > 64
                || req.price() == null || req.price().signum() < 0 || req.stock() < 0
                || req.price().compareTo(new java.math.BigDecimal("99999999.99")) > 0
                || (req.imageFile() != null && req.imageFile().length() > 128)) {
            throw new BizException(ResultCode.BAD_REQUEST, "请检查商品名称、价格、库存和图片文件名");
        }
        return Db.inTransaction(conn -> {
            long shop = shopId(conn, session);
            long id;
            if (req.id() == null) {
                try (PreparedStatement ps = conn.prepareStatement("""
                        INSERT INTO products (name, price, stock, on_sale, image_file, shop_id)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """, Statement.RETURN_GENERATED_KEYS)) {
                    bindProduct(ps, req);
                    ps.setLong(6, shop);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("未取得商品编号");
                        id = keys.getLong(1);
                    }
                }
            } else {
                id = req.id();
                findProduct(conn, id, shop);
                try (PreparedStatement ps = conn.prepareStatement("""
                        UPDATE products SET name=?, price=?, stock=?, on_sale=?, image_file=?
                        WHERE id=? AND shop_id=?
                        """)) {
                    bindProduct(ps, req);
                    ps.setLong(6, id);
                    ps.setLong(7, shop);
                    ps.executeUpdate();
                }
            }
            return findProduct(conn, id, shop);
        });
    }

    private List<Order> orders(Session session) throws SQLException {
        return Db.withConnection(conn -> OrderReader.findWhere(conn, "o.shop_id = ?", shopId(conn, session)));
    }

    private Order change(Session session, long id, OrderStatus from, OrderStatus to) throws SQLException {
        Order result = Db.inTransaction(conn -> {
            long shop = shopId(conn, session);
            Order before = OrderReader.findById(conn, id);
            if (before == null) throw new BizException(ResultCode.NOT_FOUND, "订单不存在");
            if (before.shopId() != shop) throw new BizException(ResultCode.FORBIDDEN, "只能处理本店订单");
            try (PreparedStatement ps = conn.prepareStatement("""
                    UPDATE orders SET status = ? WHERE id = ? AND shop_id = ? AND status = ?
                    """)) {
                ps.setString(1, to.name());
                ps.setLong(2, id);
                ps.setLong(3, shop);
                ps.setString(4, from.name());
                if (ps.executeUpdate() != 1) throw new BizException(ResultCode.INVALID_STATE, "订单状态已变化，请刷新");
            }
            if (to == OrderStatus.REFUNDED) refund(conn, before);
            return OrderReader.findById(conn, id);
        });
        Push.orderUpdated(result);
        return result;
    }

    private void refund(Connection conn, Order order) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET balance = balance + ? WHERE id = ?")) {
            ps.setBigDecimal(1, order.totalAmount());
            ps.setLong(2, order.studentId());
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement("UPDATE products SET stock = stock + ? WHERE id = ?")) {
            for (OrderItem item : order.items()) {
                ps.setInt(1, item.quantity());
                ps.setLong(2, item.productId());
                ps.executeUpdate();
            }
        }
    }
}
