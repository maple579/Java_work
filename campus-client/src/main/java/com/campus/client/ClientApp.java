package com.campus.client;

import com.campus.client.net.MockData;
import com.campus.client.net.MockTransport;
import com.campus.client.net.Net;
import com.campus.client.net.SocketTransport;
import javafx.application.Application;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

/** JavaFX 应用。不要直接运行它，运行 ClientMain 或 MockClientMain。 */
public class ClientApp extends Application {
    public static final String HOST = "127.0.0.1";
    public static final int PORT = 18888;

    static volatile boolean mockMode = false;

    public static boolean isMockMode() {
        return mockMode;
    }

    @Override
    public void start(Stage stage) {
        Navigator.init(stage);
        try {
            if (mockMode) {
                MockTransport mock = new MockTransport();
                MockData.install(mock);
                Net.use(mock);
            } else {
                Net.use(new SocketTransport(HOST, PORT));
            }
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR, e.getMessage());
            alert.setHeaderText("无法连接服务端");
            alert.showAndWait();
        }
        Navigator.showLogin();
        stage.show();
    }

    @Override
    public void stop() {
        Net.shutdown();
    }
}
