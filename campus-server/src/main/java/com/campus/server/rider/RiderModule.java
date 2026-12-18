package com.campus.server.rider;

import com.campus.common.dto.Empty;
import com.campus.common.dto.IdReq;
import com.campus.common.model.Order;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import com.campus.server.core.*;
import com.campus.server.db.Db;
import com.campus.server.db.OrderReader;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Objects;

/**
 * 骑手业务（负责人 D）。
 * 待注册：AVAILABLE_ORDERS、CLAIM_ORDER、MY_DELIVERIES、CONFIRM_DELIVERED。
 * 抢单用条件更新：UPDATE orders SET rider_id = ?, status = 'DELIVERING'
 *                 WHERE id = ? AND status = 'WAITING_DELIVERY' AND rider_id IS NULL
 * 受影响行数为 1 才算成功，并在同一事务插入 delivery_records；否则抛 BizException(ALREADY_CLAIMED)。
 */
public class RiderModule implements HandlerModule {
    @Override
    public void register(HandlerRegistry registry) {
        registry.register(MessageType.AVAILABLE_ORDERS, (Session s, Empty req) ->
                Db.withConnection(conn -> OrderReader.findWhere(conn, "o.status = 'WAITING_DELIVERY' AND o.rider_id IS NULL")));
        registry.register(MessageType.CLAIM_ORDER, this::claim);
        registry.register(MessageType.MY_DELIVERIES, (Session s, Empty req) ->
                Db.withConnection(conn -> OrderReader.findWhere(conn, "o.rider_id = ?", s.userId())));
        registry.register(MessageType.CONFIRM_DELIVERED, this::deliver);
    }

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
