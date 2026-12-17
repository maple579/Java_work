package com.campus.client.ui.login;

import com.campus.client.Navigator;
import com.campus.client.net.Net;
import com.campus.common.dto.LoginReq;
import com.campus.common.dto.UserInfo;
import com.campus.common.protocol.MessageType;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

/**
 * 登录页（负责人 B，任务 B04）。
 * 当前是能用的最简版本，方便其他人登录测试；B 可以整体重写，但保留 create() 签名，
 * 登录成功后仍调用 Navigator.goHome(user)。
 */
public final class LoginView {
    private LoginView() {
    }

    public static Parent create() {
        TextField username = new TextField();
        username.setPromptText("账号，例如 student01");
        PasswordField password = new PasswordField();
        password.setPromptText("密码");
        Label error = new Label();
        error.getStyleClass().add("error-text");
        Button login = new Button("登录");
        login.setDefaultButton(true);
        login.setOnAction(e -> {
            error.setText("");
            Net.call(MessageType.LOGIN, new LoginReq(username.getText().trim(), password.getText()),
                    (UserInfo user) -> Navigator.goHome(user),
                    error::setText);
        });

        VBox box = new VBox(12, new Label("校园外卖及智能配送系统"), username, password, login, error);
        box.setAlignment(Pos.CENTER);
        box.setMaxWidth(280);
        VBox root = new VBox(box);
        root.setAlignment(Pos.CENTER);
        return root;
    }
}
