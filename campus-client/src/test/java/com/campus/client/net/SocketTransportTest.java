package com.campus.client.net;

import com.campus.common.dto.LoginReq;
import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class SocketTransportTest {
    @Test
    void sendLoginAndReadResponse() throws Exception {
        String host = "127.0.0.1";
        try (var listener = new ServerSocket(0, 1, InetAddress.getByName(host))) {
            var client = new SocketTransport(host, listener.getLocalPort());
            var received = new LinkedBlockingQueue<Message>();
            client.start(received::add);
            try (var peer = listener.accept()) {
                peer.setSoTimeout(3000);
                var in = new BufferedReader(new InputStreamReader(peer.getInputStream(), UTF_8));
                Message login = Message.request("1", MessageType.LOGIN,
                        Json.toTree(new LoginReq("学生甲", "123456")));
                client.send(login);
                assertEquals(login, Json.parseLine(in.readLine()));

                Message reply = Message.fail("1", MessageType.LOGIN, ResultCode.NOT_IMPLEMENTED, "登录尚未实现");
                peer.getOutputStream().write((Json.toLine(reply) + "\n").getBytes(UTF_8));
                Message response = received.poll(3, TimeUnit.SECONDS);
                assertNotNull(response);
                // Java null 和 Gson 的 JsonNull 在传输时都表示 JSON null。
                assertEquals(Json.toLine(reply), Json.toLine(response));
            } finally {
                client.close();
            }
        }
    }
}
