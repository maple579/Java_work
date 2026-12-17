package com.campus.server.core;

import com.campus.common.dto.IdReq;
import com.campus.common.model.Role;
import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 分发器的基本行为，不需要数据库和网络。
 * 各成员测试自己的处理器时可以照这个写法：创建 Session.loggedIn(...)，直接调用 dispatch。
 */
class HandlerRegistryTest {

    private static Message req(MessageType type, Object data) {
        return Message.request("t1", type, Json.toTree(data));
    }

    @Test
    void requiresLogin() {
        HandlerRegistry r = new HandlerRegistry();
        Message resp = r.dispatch(new Session(), req(MessageType.MY_ORDERS, null));
        assertEquals(ResultCode.NOT_LOGGED_IN, resp.code());
    }

    @Test
    void checksRole() {
        HandlerRegistry r = new HandlerRegistry();
        Session student = Session.loggedIn(1, "student01", Role.STUDENT);
        Message resp = r.dispatch(student, req(MessageType.CLAIM_ORDER, new IdReq(1)));
        assertEquals(ResultCode.FORBIDDEN, resp.code());
    }

    @Test
    void reportsNotImplemented() {
        HandlerRegistry r = new HandlerRegistry();
        Session rider = Session.loggedIn(3, "rider01", Role.RIDER);
        Message resp = r.dispatch(rider, req(MessageType.CLAIM_ORDER, new IdReq(1)));
        assertEquals(ResultCode.NOT_IMPLEMENTED, resp.code());
    }

    @Test
    void convertsRequestAndBizException() {
        HandlerRegistry r = new HandlerRegistry();
        r.register(MessageType.CLAIM_ORDER, (Session s, IdReq q) -> {
            throw new BizException(ResultCode.ALREADY_CLAIMED, "订单 " + q.id() + " 已被抢走");
        });
        Session rider = Session.loggedIn(3, "rider01", Role.RIDER);
        Message resp = r.dispatch(rider, req(MessageType.CLAIM_ORDER, new IdReq(7)));
        assertEquals(ResultCode.ALREADY_CLAIMED, resp.code());
        assertEquals("订单 7 已被抢走", resp.message());
        assertEquals("t1", resp.requestId());
    }
}
