package com.campus.delivery.client;

import com.campus.delivery.client.network.ServerConnection;
import com.campus.delivery.common.protocol.Response;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.net.URL;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证四个 FXML 页面可加载、控制器注入正确；网络请求用桩连接返回空数据，不接触数据库。
 */
class FxmlLoadTest {

    private static final CountDownLatch FX_READY = new CountDownLatch(1);

    @BeforeAll
    static void startJavaFx() throws Exception {
        try {
            Platform.startup(FX_READY::countDown);
        } catch (IllegalStateException alreadyStarted) {
            FX_READY.countDown();
        }
        assertTrue(FX_READY.await(15, TimeUnit.SECONDS), "JavaFX 工具包启动超时");

        Field field = ClientApp.class.getDeclaredField("connection");
        field.setAccessible(true);
        field.set(null, new StubConnection());
    }

    @AfterAll
    static void stopJavaFx() {
        try {
            Platform.exit();
        } catch (RuntimeException ignored) {
            // 工具包已退出时忽略
        }
    }

    @Test
    void allFxmlViewsLoad() throws Exception {
        for (String fileName : new String[]{"login.fxml", "student-view.fxml", "merchant-view.fxml", "rider-view.fxml"}) {
            Parent root = loadOnFxThread(fileName);
            assertNotNull(root, fileName + " 加载失败");
        }
    }

    private Parent loadOnFxThread(String fileName) throws Exception {
        FutureTask<Parent> task = new FutureTask<>(() -> {
            URL url = FxmlLoadTest.class.getResource("/com/campus/delivery/client/fxml/" + fileName);
            assertNotNull(url, "找不到 " + fileName);
            Parent root = new FXMLLoader(url).load();
            Scene scene = new Scene(root);
            URL css = FxmlLoadTest.class.getResource("/com/campus/delivery/client/css/app.css");
            if (css != null) {
                scene.getStylesheets().add(css.toExternalForm());
            }
            root.applyCss();
            root.layout();
            return root;
        });
        Platform.runLater(task);
        return task.get(15, TimeUnit.SECONDS);
    }

    private static class StubConnection extends ServerConnection {
        @Override
        public CompletableFuture<Response> request(String type, Object data) {
            return CompletableFuture.completedFuture(Response.ok("stub", null));
        }
    }
}
