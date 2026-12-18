package com.campus.delivery.common.dto;

import com.campus.delivery.common.enums.OrderStatus;

/**
 * 订单推送事件。
 */
public class OrderEvent {

    public String orderNo;
    public OrderStatus status;
    public String event;

    public OrderEvent() {
    }

    public OrderEvent(String orderNo, OrderStatus status, String event) {
        this.orderNo = orderNo;
        this.status = status;
        this.event = event;
    }
}
