package com.campus.client.ui.login;

import com.campus.client.Navigator;
import com.campus.client.net.Net;
import com.campus.common.dto.LoginReq;
import com.campus.common.dto.UserInfo;
import com.campus.common.protocol.MessageType;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * login.fxml 的控制器（负责人 B，任务 B04）。
 * 带 @FXML 的字段会被自动绑定到 fxml 里 fx:id 相同的控件；onLogin 绑定到登录按钮的 onAction。
 */
public class LoginController {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label errorLabel;

    @FXML
    private void onLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("请输入账号和密码");
            return;
        }

        // 异步请求：发出去就返回，结果回来后再调用下面两个 lambda 之一（成功 / 失败）
        Net.call(MessageType.LOGIN, new LoginReq(username, password),
                (UserInfo user) -> Navigator.goHome(user),
                reason -> errorLabel.setText("登录失败：" + reason));
    }
}
