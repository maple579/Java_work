package com.campus.client.net;

import com.campus.common.protocol.Message;

import java.io.IOException;
import java.util.function.Consumer;

/**
 * 真实的 Socket 连接（负责人 A，任务 A04）。
 * <p>
 * 要求：连接 host:port；send 把 Json.toLine(message) 加换行写出（UTF-8，写操作加锁）；
 * start 启动一个后台守护线程逐行读取，Json.parseLine 后交给 receiver；
 * 读到流结束或异常时调用 Net.connectionLost(原因)。
 */
public class SocketTransport implements Transport {
    private final String host;
    private final int port;

    public SocketTransport(String host, int port) {
        this.host = host;
        this.port = port;
    }

    @Override
    public void start(Consumer<Message> receiver) throws IOException {
        throw new IOException("SocketTransport 尚未实现（A04），无法连接 " + host + ":" + port
                + "。开发界面请运行 MockClientMain。");
    }

    @Override
    public void send(Message message) throws IOException {
        throw new IOException("未连接服务端");
    }

    @Override
    public void close() {
    }
}
