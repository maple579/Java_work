package com.campus.delivery.server.net;

import com.campus.delivery.common.protocol.ErrorCode;
import com.campus.delivery.common.protocol.Request;
import com.campus.delivery.common.protocol.Response;
import com.campus.delivery.common.util.JsonUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * TCP 服务端：接收线程 + 连接读取线程池 + 业务线程池。
 */
public class TcpServer {

    private static final Logger LOG = LoggerFactory.getLogger(TcpServer.class);

    private final int port;
    private final SessionManager sessionManager;
    private final MessageRouter router;
    private final ExecutorService ioPool = Executors.newCachedThreadPool();
    private final ExecutorService businessPool =
            Executors.newFixedThreadPool(Math.max(4, Runtime.getRuntime().availableProcessors()));
    private final CountDownLatch termination = new CountDownLatch(1);
    private volatile boolean running;
    private ServerSocket serverSocket;

    public TcpServer(int port, SessionManager sessionManager, MessageRouter router) {
        this.port = port;
        this.sessionManager = sessionManager;
        this.router = router;
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket();
        serverSocket.setReuseAddress(true);
        serverSocket.bind(new InetSocketAddress("127.0.0.1", port));
        running = true;
        Thread acceptThread = new Thread(this::acceptLoop, "campus-accept-loop");
        acceptThread.setDaemon(false);
        acceptThread.start();
        LOG.info("CampusDelivery TCP 服务端已启动：127.0.0.1:{}", port);
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                ClientSession session;
                try {
                    session = new ClientSession(socket);
                } catch (IOException e) {
                    LOG.warn("初始化客户端连接失败：{}", e.getMessage());
                    try {
                        socket.close();
                    } catch (IOException ignored) {
                        // ignore
                    }
                    continue;
                }
                sessionManager.add(session);
                ioPool.execute(() -> readLoop(session));
            } catch (IOException e) {
                if (running) {
                    LOG.warn("接收客户端连接失败：{}", e.getMessage());
                }
            }
        }
    }

    private void readLoop(ClientSession session) {
        try {
            String line;
            while ((line = session.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                Request request;
                try {
                    request = JsonUtil.fromJson(line, Request.class);
                } catch (Exception e) {
                    session.send(Response.error(null, ErrorCode.INVALID_REQUEST, "请求不是合法 JSON"));
                    continue;
                }
                if (request == null) {
                    session.send(Response.error(null, ErrorCode.INVALID_REQUEST, "请求为空"));
                    continue;
                }
                businessPool.execute(() -> process(session, request));
            }
        } catch (IOException e) {
            if (running) {
                LOG.info("客户端连接断开：{}", session.getId());
            }
        } finally {
            sessionManager.remove(session);
            session.close();
        }
    }

    private void process(ClientSession session, Request request) {
        Response response = router.handle(session, request);
        session.send(response);
    }

    public void close() {
        running = false;
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
            // ignore
        }
        sessionManager.closeAll();
        ioPool.shutdownNow();
        businessPool.shutdownNow();
        try {
            ioPool.awaitTermination(2, TimeUnit.SECONDS);
            businessPool.awaitTermination(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        termination.countDown();
    }

    public void awaitTermination() throws InterruptedException {
        termination.await();
    }
}
