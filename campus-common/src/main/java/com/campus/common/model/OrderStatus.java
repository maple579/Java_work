package com.campus.common.model;

/**
 * 订单状态。数据库 orders.status 存枚举名（英文），界面显示 {@link #label()}。
 *
 * <pre>
 * 下单支付 → WAITING_ACCEPT
 * WAITING_ACCEPT  --商家接单--> COOKING
 * WAITING_ACCEPT  --商家拒单--> REFUNDED（退余额、恢复库存）
 * COOKING         --商家出餐--> WAITING_DELIVERY
 * WAITING_DELIVERY --骑手抢单--> DELIVERING
 * DELIVERING      --骑手送达--> DELIVERED
 * DELIVERED       --学生收货--> COMPLETED
 * </pre>
 */
public enum OrderStatus {
    WAITING_ACCEPT("待接单"),
    COOKING("制作中"),
    WAITING_DELIVERY("待配送"),
    DELIVERING("配送中"),
    DELIVERED("已送达"),
    COMPLETED("已完成"),
    REFUNDED("已退款");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** 终态不能再变化。 */
    public boolean isFinal() {
        return this == COMPLETED || this == REFUNDED;
    }
}
