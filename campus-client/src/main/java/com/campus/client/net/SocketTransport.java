package com.campus.client.net;

import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.google.gson.JsonParseException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;

import static java.nio.charset.StandardCharsets.UTF_8;

/** 后台线程读消息，Net 负责把响应和推送转交 JavaFX 线程。 */
final class SocketTransport {
    private Socket socket;

    void connect(String host, int port) throws IOException {
        socket = new Socket(host, port);
        Thread thread = new Thread(this::receive, "campus-receiver");
        thread.setDaemon(true);
        thread.start();
    }

    private void receive() {
        String reason = "服务端已关闭";
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), UTF_8));
            String line;
            while ((line = in.readLine()) != null) {
                Net.receive(Json.parseLine(line));
            }
        } catch (IOException | JsonParseException e) {
            reason = e.getMessage();
        } finally {
            if (!socket.isClosed()) {
                close();
                Net.connectionLost(reason);
            }
        }
    }

    synchronized void send(Message message) throws IOException {
        if (socket == null || socket.isClosed()) {
            throw new IOException("未连接服务端");
        }
        socket.getOutputStream().write((Json.toLine(message) + "\n").getBytes(UTF_8));
    }

    void close() {
        if (socket == null) {
            return;
        }
        try {
            socket.close();
        } catch (IOException e) {
            System.err.println("关闭连接失败：" + e.getMessage());
        }
    }
}
