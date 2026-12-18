package com.campus.delivery.common.dto;

import com.campus.delivery.common.model.Order;

/**
 * 骑手当前任务：订单 + 取餐点到收货点的路径。
 */
public class RiderTask {

    public Order order;
    public RouteResult route;

    public RiderTask() {
    }

    public RiderTask(Order order, RouteResult route) {
        this.order = order;
        this.route = route;
    }
}
