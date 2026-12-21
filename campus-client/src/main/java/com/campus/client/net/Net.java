package com.campus.client.net;

import com.campus.common.dto.Requests.Empty;
import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.MessageType;
import com.google.gson.JsonElement;
import javafx.application.Platform;
import javafx.scene.control.Alert;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/** 客户端统一收发消息。界面更新必须在 JavaFX 线程上执行。 */
public final class Net {
    // 每个请求都有编号，收到回复后，按编号找到对应的成功和失败处理方法。
    private record Pending(Consumer<JsonElement> onOk, Consumer<String> onError) {}

    private static final Map<String, Pending> PENDING = new ConcurrentHashMap<>();
    private static final Map<MessageType, List<Consumer<JsonElement>>> LISTENERS = new ConcurrentHashMap<>();
    private static final AtomicLong SEQ = new AtomicLong();
    private static final SocketTransport connection = new SocketTransport();

    private Net() {
    }

    public static void connect(String host, int port) throws IOException {
        connection.connect(host, port);
    }

    public static void shutdown() {
        connection.close();
    }

    /** 发送请求；失败时弹出错误提示框。 */
    public static <T> void call(MessageType type, Object request, Consumer<T> onOk) {
        call(type, request, onOk, Net::showError);
    }

    /** type 决定响应数据的类型，例如 LIST_PRODUCTS 返回商品列表。 */
    public static <T> void call(MessageType type, Object request, Consumer<T> onOk, Consumer<String> onErr) {
        String id = "c" + SEQ.incrementAndGet();
        PENDING.put(id, new Pending(decode(type, onOk), onErr));
        Object body = request == null ? Empty.INSTANCE : request;
        try {
            connection.send(Message.request(id, type, Json.toTree(body)));
        } catch (IOException | RuntimeException e) {
            if (PENDING.remove(id) != null) {
                fx(() -> onErr.accept("发送失败：" + e.getMessage()));
            }
        }
    }

    /** 监听服务端推送，例如 ORDER_UPDATED。 */
    public static <T> void onPush(MessageType type, Consumer<T> listener) {
        List<Consumer<JsonElement>> listeners = LISTENERS.computeIfAbsent(type, key -> new CopyOnWriteArrayList<>());
        listeners.add(decode(type, listener));
    }

    // 接收线程把 JSON 转成具体对象，再交给 JavaFX 更新页面。
    private static <T> Consumer<JsonElement> decode(MessageType type, Consumer<T> callback) {
        return data -> {
            T result = Json.fromTree(data, type.responseType());
            fx(() -> callback.accept(result));
        };
    }

    /** 切换页面时清除旧页面注册的监听，避免重复刷新。 */
    public static void clearPushListeners() {
        LISTENERS.clear();
    }

    /** 断开连接时通知所有还在等待响应的页面。 */
    static void connectionLost(String reason) {
        for (String id : List.copyOf(PENDING.keySet())) {
            Pending p = PENDING.remove(id);
            if (p != null) {
                fx(() -> p.onError().accept("与服务端的连接已断开：" + reason));
            }
        }
    }

    static void receive(Message m) {
        if (m == null || m.type() == null) {
            return;
        }
        if (m.isPush()) {
            for (Consumer<JsonElement> listener : LISTENERS.getOrDefault(m.type(), List.of())) {
                listener.accept(m.data());
            }
            return;
        }
        Pending p = PENDING.remove(m.requestId());
        if (p == null) {
            return;
        }
        if (m.isOk()) {
            p.onOk().accept(m.data());
        } else {
            String reason = m.message() == null ? String.valueOf(m.code()) : m.message();
            fx(() -> p.onError().accept(reason));
        }
    }

    private static void fx(Runnable r) {
        if (Platform.isFxApplicationThread()) {
            r.run();
        } else {
            Platform.runLater(r);
        }
    }

    public static void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
