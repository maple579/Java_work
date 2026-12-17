package com.campus.client.net;

import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * 离线假数据模式：不连服务端，按消息类型返回预设的假数据。
 * 用于在服务端和网络完成之前开发界面。运行 MockClientMain 即进入此模式。
 *
 * <pre>
 * mock.on(MessageType.LIST_SHOPS, req -&gt; List.of(new Shop(1, 2, "第一食堂", 2)));
 * mock.push(MessageType.ORDER_UPDATED, someOrder);   // 模拟服务端推送
 * </pre>
 */
public class MockTransport implements Transport {
    /** 在假数据函数里抛出它，表示业务失败。 */
    public static class Fail extends RuntimeException {
        private final ResultCode code;

        public Fail(ResultCode code, String message) {
            super(message);
            this.code = code;
        }
    }

    private final Map<MessageType, Function<Object, Object>> fakes = new EnumMap<>(MessageType.class);
    private Consumer<Message> receiver;

    @SuppressWarnings("unchecked")
    public <Q> void on(MessageType type, Function<Q, Object> fake) {
        fakes.put(type, (Function<Object, Object>) fake);
    }

    public void push(MessageType type, Object data) {
        if (receiver != null) {
            receiver.accept(Message.push(type, Json.toTree(data)));
        }
    }

    @Override
    public void start(Consumer<Message> receiver) {
        this.receiver = receiver;
    }

    @Override
    public void send(Message m) {
        Function<Object, Object> fake = fakes.get(m.type());
        Message reply;
        if (fake == null) {
            reply = Message.fail(m.requestId(), m.type(), ResultCode.NOT_IMPLEMENTED,
                    "假数据未提供：" + m.type() + "（负责人 " + m.type().owner() + "）");
        } else {
            try {
                Object req = Json.fromTree(m.data(), m.type().requestType());
                reply = Message.ok(m.requestId(), m.type(), Json.toTree(fake.apply(req)));
            } catch (Fail f) {
                reply = Message.fail(m.requestId(), m.type(), f.code, f.getMessage());
            }
        }
        receiver.accept(reply);
    }

    @Override
    public void close() {
    }
}
