package com.campus.delivery.client.network;

import com.campus.delivery.common.protocol.PushMessage;
import com.campus.delivery.common.protocol.Request;
import com.campus.delivery.common.protocol.Response;
import com.campus.delivery.common.util.JsonUtil;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 客户端 TCP 连接：请求异步等待、按 requestId 匹配响应、读线程分发推送。
 */
public class ServerConnection {

    public static final int DEFAULT_PORT = 18888;

    private final Gson gson = JsonUtil.gson();
    private final AtomicLong sequence = new AtomicLong();
    private final Map<String, CompletableFuture<Response>> pending = new ConcurrentHashMap<>();
    private final Object sendLock = new Object();

    private volatile Socket socket;
    private volatile BufferedReader reader;
    private volatile BufferedWriter writer;
    private volatile boolean connected;
    private volatile PushHandler pushHandler;

    public synchronized void connect() throws IOException {
        if (connected) {
            return;
        }
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // 旧连接已不可用时忽略
            }
        }
        Socket newSocket = new Socket();
        newSocket.connect(new InetSocketAddress("127.0.0.1", DEFAULT_PORT), 3000);
        socket = newSocket;
        reader = new BufferedReader(new InputStreamReader(newSocket.getInputStream(), StandardCharsets.UTF_8));
        writer = new BufferedWriter(new OutputStreamWriter(newSocket.getOutputStream(), StandardCharsets.UTF_8));
        connected = true;
        Thread thread = new Thread(this::readLoop, "campus-client-reader");
        thread.setDaemon(true);
        thread.start();
    }

    private void readLoop() {
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                JsonObject object = JsonParser.parseString(line).getAsJsonObject();
                if (object.has("requestId")) {
                    Response response = gson.fromJson(object, Response.class);
                    CompletableFuture<Response> future = pending.remove(response.getRequestId());
                    if (future != null) {
                        future.complete(response);
                    }
                } else if (object.has("type")) {
                    PushMessage push = gson.fromJson(object, PushMessage.class);
                    PushHandler handler = pushHandler;
                    if (handler != null) {
                        handler.onPush(push);
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            // 连接断开，下面统一处理
        } finally {
            connected = false;
            IOException error = new IOException("与服务器的连接已断开");
            pending.values().forEach(future -> future.completeExceptionally(error));
            pending.clear();
        }
    }

    public CompletableFuture<Response> request(String type, Object data) {
        if (!connected) {
            return CompletableFuture.failedFuture(new IOException("尚未连接服务器"));
        }
        String requestId = "r-" + sequence.incrementAndGet();
        Request request = new Request();
        request.setRequestId(requestId);
        request.setType(type);
        JsonElement payload = data == null ? JsonNull.INSTANCE : JsonUtil.toTree(data);
        request.setData(payload);

        CompletableFuture<Response> future = new CompletableFuture<>();
        pending.put(requestId, future);
        try {
            String json = JsonUtil.toJson(request);
            synchronized (sendLock) {
                writer.write(json);
                writer.newLine();
                writer.flush();
            }
        } catch (IOException e) {
            pending.remove(requestId);
            future.completeExceptionally(e);
            return future;
        }
        CompletableFuture<Response> timed = future.orTimeout(15, TimeUnit.SECONDS);
        timed.whenComplete((response, error) -> pending.remove(requestId));
        return timed;
    }

    public void setPushHandler(PushHandler handler) {
        this.pushHandler = handler;
    }

    public boolean isConnected() {
        return connected;
    }

    public synchronized void close() {
        connected = false;
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
            // ignore
        }
    }
}
