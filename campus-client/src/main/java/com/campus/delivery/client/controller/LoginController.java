package com.campus.delivery.client.controller;

import com.campus.delivery.client.ClientApp;
import com.campus.delivery.client.session.SessionContext;
import com.campus.delivery.client.util.UiRequests;
import com.campus.delivery.common.dto.LoginRequest;
import com.campus.delivery.common.dto.UserProfile;
import com.campus.delivery.common.enums.Role;
import com.campus.delivery.common.protocol.MessageTypes;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * 登录页控制器。
 */
public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Button loginButton;

    @FXML
    private Label errorLabel;

    @FXML
    private void initialize() {
        usernameField.setOnAction(event -> onLogin());
        passwordField.setOnAction(event -> onLogin());
    }

    @FXML
    private void onLogin() {
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();
        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("请输入用户名和密码");
            return;
        }
        errorLabel.setText("");
        loginButton.setDisable(true);
        try {
            ClientApp.connection().connect();
        } catch (Exception e) {
            loginButton.setDisable(false);
            errorLabel.setText("无法连接服务端 127.0.0.1:18888，请先启动 ServerMain");
            return;
        }
        LoginRequest request = new LoginRequest(username, password);
        UiRequests.request(MessageTypes.AUTH_LOGIN, request, UserProfile.class, profile -> {
            loginButton.setDisable(false);
            if (profile == null) {
                errorLabel.setText("登录失败：服务器未返回用户信息");
                return;
            }
            if (profile.role == Role.ADMIN) {
                errorLabel.setText("管理员端由 B 负责，本演示包暂未提供界面");
                ClientApp.resetConnection();
                return;
            }
            SessionContext.set(profile);
            ClientApp.showRoleView(profile);
        }, error -> {
            loginButton.setDisable(false);
            errorLabel.setText("登录失败：" + error);
        });
    }
}
