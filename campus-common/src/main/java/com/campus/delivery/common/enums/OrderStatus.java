package com.campus.delivery.common.enums;

/**
 * 订单状态及状态流转规则。
 */
public enum OrderStatus {
    PENDING_PAYMENT("待支付"),
    PENDING_ACCEPT("待接单"),
    PREPARING("制作中"),
    PENDING_DELIVERY("待配送"),
    PENDING_PICKUP("待取餐"),
    DELIVERING("配送中"),
    DELIVERED("已送达"),
    COMPLETED("已完成"),
    CANCELLED("已取消"),
    REFUNDED("已退款");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isTerminal() {
        return this == COMPLETED || this == CANCELLED || this == REFUNDED;
    }

    /**
     * 是否存在合法的单步状态流转。
     */
    public boolean canTransitionTo(OrderStatus next) {
        return switch (this) {
            case PENDING_PAYMENT -> next == PENDING_ACCEPT || next == CANCELLED;
            case PENDING_ACCEPT -> next == PREPARING || next == REFUNDED;
            case PREPARING -> next == PENDING_DELIVERY;
            case PENDING_DELIVERY -> next == PENDING_PICKUP;
            case PENDING_PICKUP -> next == DELIVERING;
            case DELIVERING -> next == DELIVERED;
            case DELIVERED -> next == COMPLETED;
            default -> false;
        };
    }
}
