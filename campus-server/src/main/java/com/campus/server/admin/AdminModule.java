package com.campus.server.admin;

import com.campus.server.core.HandlerModule;
import com.campus.server.core.HandlerRegistry;

/**
 * 管理员（负责人 B）。
 * 待注册：ADMIN_ORDERS —— 用 OrderReader.findWhere(conn, "1 = 1") 返回全部订单。
 */
public class AdminModule implements HandlerModule {
    @Override
    public void register(HandlerRegistry registry) {
    }
}
