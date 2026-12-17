package com.campus.server.admin;

import com.campus.common.model.Role;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import com.campus.server.auth.TestDb;
import com.campus.server.core.HandlerRegistry;
import com.campus.server.core.Session;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** B05 管理员查询订单。 */
class AdminModuleTest {

    private Message adminOrders(Session session) {
        HandlerRegistry registry = new HandlerRegistry();
        new AdminModule().register(registry);
        return registry.dispatch(session, Message.request("test", MessageType.ADMIN_ORDERS, null));
    }

    @Test
    void studentIsForbidden() {
        Session student = Session.loggedIn(1, "student01", Role.STUDENT);
        assertEquals(ResultCode.FORBIDDEN, adminOrders(student).code());
    }

    @Test
    void adminCanQuery() {
        TestDb.require();
        Session admin = Session.loggedIn(5, "admin01", Role.ADMIN);
        assertEquals(ResultCode.OK, adminOrders(admin).code());
    }
}
