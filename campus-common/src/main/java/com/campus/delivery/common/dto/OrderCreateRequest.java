package com.campus.delivery.common.dto;

/**
 * 学生创建订单请求（最小支撑：单商品下单）。
 */
public class OrderCreateRequest {

    public long productId;
    public int quantity;
    public long addressId;

    public OrderCreateRequest() {
    }
}
