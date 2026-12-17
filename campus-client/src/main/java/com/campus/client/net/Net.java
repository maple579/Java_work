package com.campus.client.net;

import com.campus.common.dto.Empty;
import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.MessageType;
import javafx.application.Platform;
import javafx.scene.control.Alert;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * 客户端调用服务端的唯一入口。所有回调都在 JavaFX 应用线程执行，可以直接改界面。
 *
 * <pre>
 * Net.call(MessageType.LIST_SHOPS, null, (List&lt;Shop&gt; shops) -&gt; table.getItems().setAll(shops));
 * Net.call(MessageType.CLAIM_ORDER, new IdReq(id), (Order o) -&gt; refresh(), err -&gt; showTip(err));
 * Net.onPush(MessageType.ORDER_UPDATED, (Order o) -&gt; refresh());
 * </pre>
 */
public final class Net {
    private record Pending(MessageType type, Consumer<Object> onOk, Consumer<String> onErr) {
    }

    private static final Map<String, Pending> PENDING = new ConcurrentHashMap<>();
    private static final Map<MessageType, List<Consumer<Object>>> LISTENERS = new ConcurrentHashMap<>();
    private static final AtomicLong SEQ = new AtomicLong();
    private static volatile Transport transport;

    private Net() {
    }

    /** 启动时由 ClientApp 调用一次。 */
    public static synchronized void use(Transport t) throws IOException {
        if (transport != null) {
            transport.close();
        }
        transport = t;
        t.start(Net::receive);
    }

    public static void shutdown() {
        Transport t = transport;
        if (t != null) {
            t.close();
        }
    }

    /** 发送请求；失败时弹出错误提示框。 */
    public static <T> void call(MessageType type, Object request, Consumer<T> onOk) {
        call(type, request, onOk, Net::showError);
    }

    /**
     * 发送请求。
     *
     * @param request 请求数据，类型必须与 type.requestType() 一致；无参数传 null
     * @param onOk    成功回调，参数类型与 type.responseType() 一致
     * @param onErr   失败回调，参数是给用户看的失败原因
     */
    @SuppressWarnings("unchecked")
    public static <T> void call(MessageType type, Object request, Consumer<T> onOk, Consumer<String> onErr) {
        String id = "c" + SEQ.incrementAndGet();
        PENDING.put(id, new Pending(type, (Consumer<Object>) onOk, onErr));
        Object body = request == null ? Empty.INSTANCE : request;
        try {
            Transport t = transport;
            if (t == null) {
                throw new IOException("未连接服务端");
            }
            t.send(Message.request(id, type, Json.toTree(body)));
        } catch (IOException | RuntimeException e) {
            PENDING.remove(id);
            fx(() -> onErr.accept("发送失败：" + e.getMessage()));
        }
    }

    /** 监听服务端推送，例如 ORDER_UPDATED。 */
    @SuppressWarnings("unchecked")
    public static <T> void onPush(MessageType type, Consumer<T> listener) {
        LISTENERS.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add((Consumer<Object>) listener);
    }

    /** 切换页面时清除旧页面注册的监听，避免重复刷新。 */
    public static void clearPushListeners() {
        LISTENERS.clear();
    }

    /** 连接断开时由 Transport 调用：所有等待中的请求都以失败结束。 */
    public static void connectionLost(String reason) {
        for (String id : List.copyOf(PENDING.keySet())) {
            Pending p = PENDING.remove(id);
            if (p != null) {
                fx(() -> p.onErr().accept("与服务端的连接已断开：" + reason));
            }
        }
    }

    private static void receive(Message m) {
        if (m == null || m.type() == null) {
            return;
        }
        if (m.isPush()) {
            Object data = Json.fromTree(m.data(), m.type().responseType());
            for (Consumer<Object> l : LISTENERS.getOrDefault(m.type(), List.of())) {
                fx(() -> l.accept(data));
            }
            return;
        }
        Pending p = PENDING.remove(m.requestId());
        if (p == null) {
            return;
        }
        if (m.isOk()) {
            Object data = Json.fromTree(m.data(), p.type().responseType());
            fx(() -> p.onOk().accept(data));
        } else {
            String reason = m.message() == null ? String.valueOf(m.code()) : m.message();
            fx(() -> p.onErr().accept(reason));
        }
    }

    private static void fx(Runnable r) {
        if (Platform.isFxApplicationThread()) {
            r.run();
        } else {
            Platform.runLater(r);
        }
    }

    private static void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
