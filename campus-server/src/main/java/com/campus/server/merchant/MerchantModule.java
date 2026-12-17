package com.campus.server.merchant;

import com.campus.server.core.HandlerModule;
import com.campus.server.core.HandlerRegistry;

/**
 * 商家业务（负责人 D）。
 * 待注册：MY_SHOP_PRODUCTS、SAVE_PRODUCT、SHOP_ORDERS、ACCEPT_ORDER、REJECT_ORDER、FINISH_COOKING。
 * 当前商家的店铺：SELECT * FROM shops WHERE owner_id = session.userId()。
 * 每次改订单状态后调用 Push.orderUpdated(order)。
 */
public class MerchantModule implements HandlerModule {
    @Override
    public void register(HandlerRegistry registry) {
    }
}
