package com.campus.server.rider;

import com.campus.server.core.HandlerModule;
import com.campus.server.core.HandlerRegistry;

/**
 * 骑手业务（负责人 D）。
 * 待注册：AVAILABLE_ORDERS、CLAIM_ORDER、MY_DELIVERIES、CONFIRM_DELIVERED。
 * 抢单用条件更新：UPDATE orders SET rider_id = ?, status = 'DELIVERING'
 *                 WHERE id = ? AND status = 'WAITING_DELIVERY' AND rider_id IS NULL
 * 受影响行数为 1 才算成功，并在同一事务插入 delivery_records；否则抛 BizException(ALREADY_CLAIMED)。
 */
public class RiderModule implements HandlerModule {
    @Override
    public void register(HandlerRegistry registry) {
    }
}
