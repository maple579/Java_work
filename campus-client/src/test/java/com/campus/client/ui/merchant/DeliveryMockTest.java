package com.campus.client.ui.merchant;

import com.campus.client.AppContext;
import com.campus.client.net.MockTransport;
import com.campus.client.ui.rider.RiderMock;
import com.campus.common.dto.IdReq;
import com.campus.common.dto.UserInfo;
import com.campus.common.model.Order;
import com.campus.common.model.OrderStatus;
import com.campus.common.model.Role;
import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeliveryMockTest {
    @Test
    void merchantAndRiderShareOrders() {
        MockTransport mock = new MockTransport();
        MerchantMock.install(mock);
        RiderMock.install(mock);
        List<Message> replies = new ArrayList<>();
        mock.start(replies::add);
        try {
            IdReq id = new IdReq(101);
            assertEquals(ResultCode.OK, call(mock, replies, MessageType.ACCEPT_ORDER, id).code());
            assertEquals(ResultCode.OK, call(mock, replies, MessageType.FINISH_COOKING, id).code());
            AppContext.setCurrentUser(new UserInfo(3, "rider01", "骑手甲", Role.RIDER, BigDecimal.ZERO));
            assertEquals(ResultCode.OK, call(mock, replies, MessageType.CLAIM_ORDER, id).code());
            AppContext.setCurrentUser(new UserInfo(4, "rider02", "骑手乙", Role.RIDER, BigDecimal.ZERO));
            assertEquals(ResultCode.ALREADY_CLAIMED, call(mock, replies, MessageType.CLAIM_ORDER, id).code());
            assertEquals(ResultCode.FORBIDDEN, call(mock, replies, MessageType.CONFIRM_DELIVERED, id).code());
            AppContext.setCurrentUser(new UserInfo(3, "rider01", "骑手甲", Role.RIDER, BigDecimal.ZERO));
            Message delivered = call(mock, replies, MessageType.CONFIRM_DELIVERED, id);
            assertEquals(ResultCode.OK, delivered.code());
            assertEquals(OrderStatus.DELIVERED, Json.<Order>fromTree(delivered.data(), Order.class).status());
        } finally {
            AppContext.setCurrentUser(null);
        }
    }

    private Message call(MockTransport mock, List<Message> replies, MessageType type, Object request) {
        mock.send(Message.request("D-test", type, Json.toTree(request)));
        return replies.getLast();
    }
}
