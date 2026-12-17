package com.campus.client.net;

import com.campus.common.protocol.Message;

import java.io.IOException;
import java.util.function.Consumer;

/** 消息传输方式：真实 Socket（SocketTransport）或离线假数据（MockTransport）。 */
public interface Transport {

    /** 建立连接；之后收到的每条消息（响应或推送）都交给 receiver，可以在任意线程调用。 */
    void start(Consumer<Message> receiver) throws IOException;

    void send(Message message) throws IOException;

    void close();
}
