package com.campus.client.ui.student;

import com.campus.client.net.MockTransport;
import com.campus.client.net.Net;
import javafx.application.Platform;
import javafx.scene.Scene;
import org.junit.jupiter.api.Test;

import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 在有图形桌面的环境运行。模拟店铺列表比 JavaFX 首次布局更早返回。 */
class MenuPaneIT {
    @Test
    void firstShopLoadsBeforeLayout() throws Exception {
        var task = new FutureTask<>(() -> {
            var mock = new MockTransport();
            StudentMock.install(mock);
            Net.use(mock);
            var menu = new MenuPane(null);
            menu.loadShops();
            new Scene(menu, 1000, 600);
            menu.applyCss();
            menu.layout();
            return menu.lookupAll(".menu-item-row").size();
        });
        Platform.startup(task);
        try {
            assertEquals(5, task.get(10, TimeUnit.SECONDS));
        } finally {
            Net.shutdown();
            Platform.exit();
        }
    }
}
