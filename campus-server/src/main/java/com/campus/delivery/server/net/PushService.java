package com.campus.delivery.server.net;

import com.campus.delivery.common.dto.OrderEvent;
import com.campus.delivery.common.model.Order;
import com.campus.delivery.common.protocol.MessageTypes;
import com.campus.delivery.common.protocol.PushMessage;
import com.campus.delivery.common.util.JsonUtil;

/**
 * 订单状态推送：在数据库事务提交后调用。
 */
public class PushService {

    private final SessionManager sessionManager;

    public PushService(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    public void orderEvent(Order order, String event) {
        OrderEvent data = new OrderEvent(order.getOrderNo(), order.getStatus(), event);
        PushMessage push = new PushMessage(MessageTypes.PUSH_ORDER_EVENT, JsonUtil.toTree(data));
        sessionManager.broadcast(push);
    }
}
