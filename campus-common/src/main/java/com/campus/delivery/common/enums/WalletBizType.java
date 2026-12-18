package com.campus.delivery.common.enums;

/**
 * 钱包流水业务类型。
 */
public enum WalletBizType {
    PAY("支付"),
    REFUND("退款"),
    RIDER_INCOME("骑手配送收入");

    private final String label;

    WalletBizType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
