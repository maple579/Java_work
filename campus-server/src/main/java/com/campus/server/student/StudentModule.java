package com.campus.server.student;

import com.campus.server.core.HandlerModule;
import com.campus.server.core.HandlerRegistry;

/**
 * 学生业务（负责人 C）。
 * 待注册：LIST_SHOPS、LIST_PRODUCTS、PLACE_ORDER、MY_ORDERS、CONFIRM_RECEIPT。
 * PLACE_ORDER 必须在 Db.inTransaction 中完成，提交后调用 Push.orderUpdated(order)。
 */
public class StudentModule implements HandlerModule {
    @Override
    public void register(HandlerRegistry registry) {
    }
}
