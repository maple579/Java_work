package com.campus.delivery.server.net;

import com.campus.delivery.common.dto.UserProfile;
import com.campus.delivery.common.util.JsonUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * 一个客户端 TCP 连接。发送加锁，避免响应和推送交叉。
 */
public class ClientSession {

    private static final Logger LOG = LoggerFactory.getLogger(ClientSession.class);

    private final String id = UUID.randomUUID().toString();
    private final Socket socket;
    private final BufferedReader reader;
    private final BufferedWriter writer;
    private final Object sendLock = new Object();
    private volatile UserProfile profile;
    private volatile boolean closed;

    public ClientSession(Socket socket) throws IOException {
        this.socket = socket;
        this.reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
    }

    public String readLine() throws IOException {
        return reader.readLine();
    }

    public void send(Object message) {
        if (closed) {
            return;
        }
        String json = JsonUtil.toJson(message);
        synchronized (sendLock) {
            try {
                writer.write(json);
                writer.newLine();
                writer.flush();
            } catch (IOException e) {
                LOG.warn("向会话 {} 发送消息失败：{}", id, e.getMessage());
                close();
            }
        }
    }

    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        try {
            socket.close();
        } catch (IOException ignored) {
            // 关闭失败无需处理
        }
    }

    public String getId() {
        return id;
    }

    public UserProfile getProfile() {
        return profile;
    }

    public void setProfile(UserProfile profile) {
        this.profile = profile;
    }

    public void clearProfile() {
        this.profile = null;
    }
}
