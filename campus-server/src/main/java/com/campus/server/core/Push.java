package com.campus.server.core;

import com.campus.common.model.Order;

/**
 * 订单状态推送入口。业务代码在**事务提交之后**调用 {@link #orderUpdated}。
 * 推给谁由 A 的实现决定；A 完成之前这里什么都不做，不影响业务测试。
 */
public final class Push {

    /** 推送的具体实现，由网络层（A）提供。 */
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
