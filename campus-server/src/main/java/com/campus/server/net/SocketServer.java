package com.campus.server.net;

import com.campus.server.core.HandlerRegistry;

/**
 * Socket 服务端（负责人 A，任务 A03、A04）。
 * <p>
 * 要求：
 * <ul>
 *   <li>只监听 127.0.0.1:port，线程池处理多个客户端</li>
 *   <li>每个连接一个 Session；逐行读取 UTF-8 JSON（Json.parseLine），交给 registry.dispatch，
 *       把结果用 Json.toLine 写回（同一连接的写操作要加锁）</li>
 *   <li>实现 Push.Service 并在 start() 中 Push.install(...)：
 *       订单推送给该订单的学生、店铺所属商家、接单骑手；状态为 WAITING_DELIVERY 时推送给所有在线骑手。
 *       推送消息用 Message.push(MessageType.ORDER_UPDATED, Json.toTree(order))</li>
 *   <li>连接断开时清理会话和线程</li>
 * </ul>
 */
public class SocketServer {
    private final int port;
    private final HandlerRegistry registry;

    public SocketServer(int port, HandlerRegistry registry) {
        this.port = port;
        this.registry = registry;
    }

    public void start() throws Exception {
        throw new UnsupportedOperationException("SocketServer 尚未实现（A03），端口 " + port);
    }
}
