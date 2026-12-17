package com.campus.common.dto;

import java.util.List;

/** 下单并支付。一个订单只包含同一店铺的商品。 */
public record PlaceOrderReq(long shopId, int destNodeId, List<CartLine> lines) {
}
