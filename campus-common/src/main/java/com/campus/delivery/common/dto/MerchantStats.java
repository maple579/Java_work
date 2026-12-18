package com.campus.delivery.common.dto;

import java.math.BigDecimal;

/**
 * 商家经营统计：仅统计已完成订单。
 */
public class MerchantStats {

    /** 已完成订单数（排除取消、退款）。 */
    public long completedOrderCount;
    /** 商品营业额：已完成订单的 goods_amount 合计（不含配送费）。 */
    public BigDecimal turnover;
    /** 已完成订单含配送费的总额，便于核对。 */
    public BigDecimal totalAmountTotal;

    public MerchantStats() {
    }

    public MerchantStats(long completedOrderCount, BigDecimal turnover, BigDecimal totalAmountTotal) {
        this.completedOrderCount = completedOrderCount;
        this.turnover = turnover;
        this.totalAmountTotal = totalAmountTotal;
    }
}
