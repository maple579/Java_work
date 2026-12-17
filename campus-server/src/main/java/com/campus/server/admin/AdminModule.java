package com.campus.server.admin;

import com.campus.common.dto.Empty;
import com.campus.common.model.Order;
import com.campus.common.protocol.MessageType;
import com.campus.server.core.HandlerModule;
import com.campus.server.core.HandlerRegistry;
import com.campus.server.core.Session;
import com.campus.server.db.Db;
import com.campus.server.db.OrderReader;

import java.util.List;

/** 管理员（负责人 B，任务 B05）：返回全部订单。筛选、搜索和导出都在客户端做。 */
public class AdminModule implements HandlerModule {

    @Override
    public void register(HandlerRegistry registry) {
        registry.register(MessageType.ADMIN_ORDERS, this::allOrders);
    }

    private List<Order> allOrders(Session session, Empty req) throws Exception {
        return Db.withConnection(conn -> OrderReader.findWhere(conn, "1 = 1"));
    }
}
