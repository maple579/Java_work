package com.campus.client.net;

import com.campus.client.ui.admin.AdminMock;
import com.campus.client.ui.login.LoginMock;
import com.campus.client.ui.map.MapMock;
import com.campus.client.ui.merchant.MerchantMock;
import com.campus.client.ui.rider.RiderMock;
import com.campus.client.ui.student.StudentMock;

/** 汇总各成员的假数据。各人只改自己包里的 XxxMock，不改这个文件。 */
public final class MockData {
    private MockData() {
    }

    public static void install(MockTransport mock) {
        LoginMock.install(mock);     // B
        AdminMock.install(mock);     // B
        MapMock.install(mock);       // A
        StudentMock.install(mock);   // C
        MerchantMock.install(mock);  // D
        RiderMock.install(mock);     // D
    }
}
