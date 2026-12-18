package com.campus.server.net;

import com.campus.common.dto.CartLine;
import com.campus.common.dto.LoginReq;
import com.campus.common.dto.PlaceOrderReq;
import com.campus.common.dto.UserInfo;
import com.campus.common.model.Order;
import com.campus.common.model.OrderStatus;
import com.campus.common.model.Role;
import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.ResultCode;
import com.campus.server.core.HandlerRegistry;
import com.campus.server.core.Push;
import com.campus.server.core.Session;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.net.Socket;
import java.util.List;

import static com.campus.common.protocol.MessageType.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class SocketServerTest {
    private final UserInfo student = new UserInfo(1, "student01", "学生", Role.STUDENT, BigDecimal.TEN);

    private Order order(OrderStatus status, Long rider) {
        return new Order(7, "NO7", 1, 8, "第一食堂", rider, 2, 9, "宿舍2栋",
                BigDecimal.TEN, status, "2026-12-17 12:00:00", List.of());
    }

    @Test
    void twoClientsAndPush() throws Exception {
        // 用测试处理器演示登录、下单、推送，不需要数据库。
        HandlerRegistry registry = new HandlerRegistry();
        registry.register(LOGIN, (Session s, LoginReq req) -> {
            s.login(student);
            return student;
        });
        registry.register(PLACE_ORDER, (Session s, PlaceOrderReq req) -> order(OrderStatus.WAITING_ACCEPT, null));

        try (var server = new SocketServer(0, registry)) {
            server.start();
            try (var first = new Socket("127.0.0.1", server.localPort());
                 var second = new Socket("127.0.0.1", server.localPort())) {
                first.setSoTimeout(3000);
                second.setSoTimeout(3000);
                var in = new BufferedReader(new InputStreamReader(first.getInputStream(), UTF_8));
                var other = new BufferedReader(new InputStreamReader(second.getInputStream(), UTF_8));

                send(first, Message.request("1", LOGIN, Json.toTree(new LoginReq("student01", "123456"))));
                assertEquals(student, Json.fromTree(Json.parseLine(in.readLine()).data(), UserInfo.class));

                var cart = new PlaceOrderReq(8, 9, List.of(new CartLine(2, 1)));
                Message request = Message.request("2", PLACE_ORDER, Json.toTree(cart));
                send(second, request);
                assertEquals(ResultCode.NOT_LOGGED_IN, Json.parseLine(other.readLine()).code());

                send(first, request);
                Message reply = Json.parseLine(in.readLine());
                assertTrue(reply.isOk());
                assertEquals("2", reply.requestId());

                Push.orderUpdated(order(OrderStatus.COOKING, null));
                Message push = Json.parseLine(in.readLine());
                assertTrue(push.isPush());
                assertEquals(ORDER_UPDATED, push.type());
                assertEquals(order(OrderStatus.COOKING, null), Json.fromTree(push.data(), Order.class));
            }
        }
    }

    private void send(Socket socket, Message request) throws Exception {
        socket.getOutputStream().write((Json.toLine(request) + "\n").getBytes(UTF_8));
    }

    @Test
    void onlyNotifyRelatedUsers() {
        Order waiting = order(OrderStatus.WAITING_DELIVERY, null);
        Order taken = order(OrderStatus.DELIVERING, 3L);
        UserInfo rider = Session.loggedIn(4, "rider02", Role.RIDER).user();
        UserInfo merchant = Session.loggedIn(2, "merchant01", Role.MERCHANT).user();
        assertTrue(SocketServer.shouldNotify(student, taken, 2));
        assertTrue(SocketServer.shouldNotify(merchant, taken, 2));
        assertFalse(SocketServer.shouldNotify(merchant, taken, 8));
        assertTrue(SocketServer.shouldNotify(rider, waiting, 2));
        assertFalse(SocketServer.shouldNotify(rider, taken, 2));
        assertTrue(SocketServer.shouldNotify(rider, order(OrderStatus.DELIVERING, 4L), 2));
    }
}
