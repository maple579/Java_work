package com.campus.server.rider;

import com.campus.common.dto.Requests.Empty;
import com.campus.common.dto.Requests.IdReq;
import com.campus.common.model.Order;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import com.campus.server.core.*;
import com.campus.server.db.Db;
import com.campus.server.db.OrderReader;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/** 抢单和送达时，在同一事务更新订单和配送记录。 */
public class RiderModule implements HandlerModule {
    @Override
    public void register(HandlerRegistry registry) {
        registry.register(MessageType.AVAILABLE_ORDERS, this::availableOrders);
        registry.register(MessageType.CLAIM_ORDER, this::claim);
        registry.register(MessageType.MY_DELIVERIES, this::myDeliveries);
        registry.register(MessageType.CONFIRM_DELIVERED, this::deliver);
    }

    private List<Order> availableOrders(Session session, Empty req) throws SQLException {
        try (Connection conn = Db.open()) {
            return OrderReader.findWhere(conn, "o.status = 'WAITING_DELIVERY' AND o.rider_id IS NULL");
        }
    }

    private List<Order> myDeliveries(Session session, Empty req) throws SQLException {
        try (Connection conn = Db.open()) {
            return OrderReader.findWhere(conn, "o.rider_id = ?", session.userId());
        }
    }

    // 只有第一个抢到订单的骑手能更新这一行，其他请求不会写配送记录。
    private Order claim(Session session, IdReq req) throws SQLException {
        Order result = Db.inTransaction(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("""
                    UPDATE orders SET rider_id = ?, status = 'DELIVERING'
                    WHERE id = ? AND status = 'WAITING_DELIVERY' AND rider_id IS NULL
                    """)) {
                ps.setLong(1, session.userId());
                ps.setLong(2, req.id());
                if (ps.executeUpdate() != 1) throw new BizException(ResultCode.ALREADY_CLAIMED, "订单已被领取或不可抢单");
            }
            try (PreparedStatement ps = conn.prepareStatement("INSERT INTO delivery_records (order_id, rider_id) VALUES (?, ?)")) {
                ps.setLong(1, req.id());
                ps.setLong(2, session.userId());
                ps.executeUpdate();
            }
            return OrderReader.findById(conn, req.id());
        });
        Push.orderUpdated(result);
        return result;
    }

    private Order deliver(Session session, IdReq req) throws SQLException {
        Order result = Db.inTransaction(conn -> {
            Order before = OrderReader.findById(conn, req.id());
            if (before == null) throw new BizException(ResultCode.NOT_FOUND, "订单不存在");
            if (!Objects.equals(before.riderId(), session.userId())) {
                throw new BizException(ResultCode.FORBIDDEN, "只能确认自己领取的订单");
            }
            try (PreparedStatement ps = conn.prepareStatement("""
                    UPDATE orders SET status = 'DELIVERED'
                    WHERE id = ? AND rider_id = ? AND status = 'DELIVERING'
                    """)) {
                ps.setLong(1, req.id());
                ps.setLong(2, session.userId());
                if (ps.executeUpdate() != 1) throw new BizException(ResultCode.INVALID_STATE, "订单不处于配送中");
            }
            try (PreparedStatement ps = conn.prepareStatement("""
                    UPDATE delivery_records SET delivered_at = CURRENT_TIMESTAMP WHERE order_id = ? AND rider_id = ?
                    """)) {
                ps.setLong(1, req.id());
                ps.setLong(2, session.userId());
                if (ps.executeUpdate() != 1) throw new BizException(ResultCode.INVALID_STATE, "未找到配送记录");
            }
            return OrderReader.findById(conn, req.id());
        });
        Push.orderUpdated(result);
        return result;
    }
}
