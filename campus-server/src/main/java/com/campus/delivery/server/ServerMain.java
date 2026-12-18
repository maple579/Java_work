package com.campus.delivery.server;

import com.campus.delivery.server.config.ServerConfig;
import com.campus.delivery.server.db.Db;
import com.campus.delivery.server.net.MessageRouter;
import com.campus.delivery.server.net.PushService;
import com.campus.delivery.server.net.SessionManager;
import com.campus.delivery.server.net.TcpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DatabaseMetaData;

/**
 * 服务端入口。
 */
public final class ServerMain {

    private static final Logger LOG = LoggerFactory.getLogger(ServerMain.class);

    private ServerMain() {
    }

    public static void main(String[] args) throws Exception {
        int port = ServerConfig.port();
        try {
            Db.init();
            try (Connection connection = Db.getConnection()) {
                DatabaseMetaData metaData = connection.getMetaData();
                LOG.info("数据库连接成功：{} {}", metaData.getDatabaseProductName(),
                        metaData.getDatabaseProductVersion());
            }
        } catch (RuntimeException e) {
            LOG.error("数据库初始化失败：{}", e.getMessage());
            LOG.error("请确认已执行 sql/01_schema.sql 和 sql/02_seed.sql，并填写 "
                    + "campus-server/src/main/resources/db.properties");
            System.exit(1);
            return;
        }

        SessionManager sessionManager = new SessionManager();
        PushService pushService = new PushService(sessionManager);
        MessageRouter router = new MessageRouter(pushService);
        TcpServer server = new TcpServer(port, sessionManager, router);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LOG.info("正在关闭 CampusDelivery 服务端...");
            server.close();
            Db.close();
        }, "shutdown-hook"));

        server.start();
        LOG.info("服务端已就绪，等待客户端连接（127.0.0.1:{}）", port);
        server.awaitTermination();
    }
}
