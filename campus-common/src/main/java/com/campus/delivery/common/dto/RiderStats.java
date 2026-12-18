package com.campus.delivery.common.dto;

import com.campus.delivery.common.model.Order;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 骑手配送历史与收入。
 */
public class RiderStats {

    public int completedOrderCount;
    public BigDecimal totalIncome;
    public BigDecimal walletIncome;
    public List<Order> history = new ArrayList<>();

    public RiderStats() {
    }
}
