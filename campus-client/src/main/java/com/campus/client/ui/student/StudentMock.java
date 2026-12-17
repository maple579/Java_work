package com.campus.client.ui.student;

import com.campus.client.net.MockTransport;

/**
 * 学生端假数据（负责人 C）：LIST_SHOPS、LIST_PRODUCTS、PLACE_ORDER、MY_ORDERS、CONFIRM_RECEIPT、MY_PROFILE。
 * 商品、店铺等数据尽量与 sql/data.sql 一致。
 */
public final class StudentMock {
    private StudentMock() {
    }

    public static void install(MockTransport mock) {
    }
}
