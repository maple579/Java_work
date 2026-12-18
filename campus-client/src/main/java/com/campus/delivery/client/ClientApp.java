package com.campus.delivery.client;

import com.campus.delivery.client.network.ServerConnection;
import com.campus.delivery.client.session.SessionContext;
import com.campus.delivery.common.dto.UserProfile;
import com.campus.delivery.common.enums.Role;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;

/**
 * JavaFX 客户端入口：四种角色共用一个程序。
 */
public class ClientApp extends Application {

    private static Stage stage;
    private static ServerConnection connection;

    @Override
    public void start(Stage primaryStage) throws IOException {
        stage = primaryStage;
        connection = new ServerConnection();
        stage.setTitle("CampusDelivery 校园外卖及智能配送系统");
        showLogin();
        stage.show();

        if ("1".equals(System.getenv("CAMPUS_SMOKE_TEST"))) {
            PauseTransition pause = new PauseTransition(Duration.seconds(1.5));
            pause.setOnFinished(event -> Platform.exit());
            pause.play();
        }
    }

    public static ServerConnection connection() {
        return connection;
    }

    public static Stage stage() {
        return stage;
    }

    public static void showLogin() {
        SessionContext.clear();
        connection.setPushHandler(null);
        try {
            Parent root = loadFxml("login.fxml");
            Scene scene = new Scene(root, 460, 540);
            applyCss(scene);
            stage.setScene(scene);
            stage.setResizable(false);
            stage.setTitle("CampusDelivery 登录");
            stage.centerOnScreen();
        } catch (IOException e) {
            throw new IllegalStateException("加载登录界面失败", e);
        }
    }

    public static void showRoleView(UserProfile profile) {
        String fxml;
        String title;
        switch (profile.role) {
            case STUDENT -> {
                fxml = "student-view.fxml";
                title = "CampusDelivery · 学生端";
            }
            case MERCHANT -> {
                fxml = "merchant-view.fxml";
                title = "CampusDelivery · 商家端";
            }
            case RIDER -> {
                fxml = "rider-view.fxml";
                title = "CampusDelivery · 骑手端";
            }
            default -> throw new IllegalStateException("不支持的客户端角色: " + profile.role);
        }
        try {
            Parent root = loadFxml(fxml);
            Scene scene = new Scene(root, 1180, 760);
            applyCss(scene);
            stage.setScene(scene);
            stage.setResizable(true);
            stage.setTitle(title);
            stage.setWidth(1220);
            stage.setHeight(820);
            stage.centerOnScreen();
        } catch (IOException e) {
            throw new IllegalStateException("加载客户端界面失败", e);
        }
    }

    /**
     * 关闭当前连接并换一个新连接对象，避免上一会话的异步消息影响下一次登录。
     */
    public static void resetConnection() {
        if (connection != null) {
            connection.close();
        }
        connection = new ServerConnection();
    }

    public static void logout() {
        resetConnection();
        showLogin();
    }

    @Override
    public void stop() {
        if (connection != null) {
            connection.close();
        }
    }

    private static Parent loadFxml(String fileName) throws IOException {
        URL url = ClientApp.class.getResource("/com/campus/delivery/client/fxml/" + fileName);
        if (url == null) {
            throw new IOException("找不到界面文件: " + fileName);
        }
        return new FXMLLoader(url).load();
    }

    private static void applyCss(Scene scene) {
        URL css = ClientApp.class.getResource("/com/campus/delivery/client/css/app.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
