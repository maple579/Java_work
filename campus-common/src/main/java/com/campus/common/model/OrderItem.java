package com.campus.common.model;

import java.math.BigDecimal;

/** 订单明细（表 order_items）。名称和单价是下单时的快照。 */
public record OrderItem(long productId, String productName, BigDecimal unitPrice, int quantity) {

    public BigDecimal subtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
