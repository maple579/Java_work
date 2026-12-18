package com.campus.delivery.common.dto;

/**
 * 以订单号为参数的多种订单操作共用请求。
 */
public class OrderActionRequest {

    public String orderNo;

    public OrderActionRequest() {
    }

    public OrderActionRequest(String orderNo) {
        this.orderNo = orderNo;
    }
}
