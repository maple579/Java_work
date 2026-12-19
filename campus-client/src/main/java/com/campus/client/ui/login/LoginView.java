package com.campus.client.ui.login;

import com.campus.client.ClientApp;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

import java.io.IOException;
import java.io.UncheckedIOException;

/** 登录页入口（负责人 B，任务 B04）。界面在 login.fxml，逻辑在 LoginController。 */
public final class LoginView {
    private LoginView() {
    }

    public static Parent create() {
        if (ClientApp.isMockMode()) return LoginMock.preview();
        try {
            return FXMLLoader.load(LoginView.class.getResource("login.fxml"));
        } catch (IOException e) {
            throw new UncheckedIOException("加载 login.fxml 失败", e);
        }
    }
}
