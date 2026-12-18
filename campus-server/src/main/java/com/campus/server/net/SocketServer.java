package com.campus.server.net;

import com.campus.common.dto.UserInfo;
import com.campus.common.model.Order;
import com.campus.common.model.OrderStatus;
import com.campus.common.model.Role;
import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.MessageType;
import com.campus.server.core.HandlerRegistry;
import com.campus.server.core.Push;
import com.campus.server.core.Session;
import com.campus.server.db.Db;
import com.google.gson.JsonParseException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static java.nio.charset.StandardCharsets.UTF_8;

/** 每个客户端独占一个会话，同一连接上的请求按发送顺序处理。 */
public class SocketServer implements AutoCloseable, Push.Service {
    private final int port;
    private final HandlerRegistry registry;
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private final Map<Socket, Session> clients = new ConcurrentHashMap<>();
    private ServerSocket listener;

    public SocketServer(int port, HandlerRegistry registry) {
        this.port = port;
        this.registry = registry;
    }

    public void start() throws IOException {
        listener = new ServerSocket(port, 50, InetAddress.getByName("127.0.0.1"));
        Push.install(this);
        pool.execute(this::acceptClients);
        System.out.println("服务端已启动 127.0.0.1:" + localPort());
    }

    int localPort() {
        return listener.getLocalPort();
    }

    private void acceptClients() {
        try {
            while (!listener.isClosed()) {
                Socket socket = listener.accept();
                clients.put(socket, new Session());
                pool.execute(() -> handle(socket));
            }
        } catch (IOException e) {
            if (!listener.isClosed()) {
                System.err.println("接收连接失败：" + e.getMessage());
            }
        } finally {
            // 停止接入后再关闭已有连接，避免遗漏刚接入的客户端。
            clients.keySet().forEach(this::disconnect);
            pool.shutdown();
        }
    }

    private void handle(Socket socket) {
        Session session = clients.get(socket);
        try (socket; var in = new BufferedReader(new InputStreamReader(socket.getInputStream(), UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                Message request = Json.parseLine(line);
                if (request != null) {
                    send(socket, registry.dispatch(session, request));
                }
            }
        } catch (IOException | JsonParseException e) {
            // 客户端中途退出或发送无效 JSON 时，只结束本次连接。
        } finally {
            clients.remove(socket);
            session.logout();
        }
    }

    // 业务响应和其他线程发来的推送可能同时写入一个连接。
    private void send(Socket socket, Message message) throws IOException {
        byte[] line = (Json.toLine(message) + "\n").getBytes(UTF_8);
        synchronized (socket) {
            socket.getOutputStream().write(line);
        }
    }

    @Override
    public void orderUpdated(Order order) {
        boolean hasMerchant = clients.values().stream().anyMatch(s -> s.role() == Role.MERCHANT);
        long ownerId = hasMerchant ? shopOwner(order.shopId()) : -1L;
        Message push = Message.push(MessageType.ORDER_UPDATED, Json.toTree(order));
        clients.forEach((socket, session) -> {
            UserInfo user = session.user();
            if (user != null && shouldNotify(user, order, ownerId)) {
                try {
                    send(socket, push);
                } catch (IOException e) {
                    disconnect(socket);
                }
            }
        });
    }

    static boolean shouldNotify(UserInfo user, Order order, long ownerId) {
        return switch (user.role()) {
            case STUDENT -> user.id() == order.studentId();
            case MERCHANT -> user.id() == ownerId;
            case RIDER -> order.status() == OrderStatus.WAITING_DELIVERY
                    || (order.riderId() != null && user.id() == order.riderId());
            case ADMIN -> false;
        };
    }

    // 订单只有店铺编号，推送给商家时需要查所属账号。
    private long shopOwner(long shopId) {
        try {
            return Db.withConnection(conn -> {
                try (var ps = conn.prepareStatement("SELECT owner_id FROM shops WHERE id = ?")) {
                    ps.setLong(1, shopId);
                    try (var rs = ps.executeQuery()) {
                        return rs.next() ? rs.getLong(1) : -1L;
                    }
                }
            });
        } catch (SQLException e) {
            // 订单已经提交，商家查询失败不影响学生和骑手收到通知。
            System.err.println("读取店铺所属账号失败：" + e.getMessage());
            return -1L;
        }
    }

    private void disconnect(Socket socket) {
        try {
            socket.close();
        } catch (IOException e) {
            System.err.println("关闭连接失败：" + e.getMessage());
        }
    }

    @Override
    public void close() throws IOException {
        if (listener != null) {
            listener.close();
        }
        Push.install(order -> { });
    }
}
