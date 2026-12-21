package com.campus.server.core;

import com.campus.common.model.Order;

/** 订单事务提交后，通过 SocketServer 通知相关用户。 */
public final class Push {

    public interface Service {
        void orderUpdated(Order order);
    }

    private static volatile Service service = order -> { };

    private Push() {
    }

    public static void install(Service s) {
        service = s;
    }

    public static void orderUpdated(Order order) {
        if (order != null) {
            service.orderUpdated(order);
        }
    }
}
