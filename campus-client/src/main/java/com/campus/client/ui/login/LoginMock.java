package com.campus.client.ui.login;

import com.campus.client.AppContext;
import com.campus.client.Navigator;
import com.campus.client.net.MockTransport;
import com.campus.common.dto.Empty;
import com.campus.common.dto.UserInfo;
import com.campus.common.model.Role;
import com.campus.common.protocol.MessageType;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;

/** 只预览界面，不接收真实账号和密码。编号与离线订单中的角色对应。 */
public final class LoginMock {
    public static void install(MockTransport mock) {
        mock.on(MessageType.LOGOUT, (Empty req) -> Empty.INSTANCE);
        mock.on(MessageType.MY_PROFILE, (Empty req) -> AppContext.currentUser());
    }

    static Parent preview() {
        var title = new Label("离线界面预览");
        title.getStyleClass().add("page-title");
        var box = new VBox(12, title, new Label("数据仅供预览。注册和登录请运行 ClientMain。"));
        box.setAlignment(Pos.CENTER);
        box.getChildren().addAll(button(1, Role.STUDENT, "学生"), button(2, Role.MERCHANT, "商家"),
                button(3, Role.RIDER, "骑手"));
        box.getChildren().add(button(4, Role.RIDER, "第二名骑手"));
        return box;
    }

    private static Button button(long id, Role role, String name) {
        Button button = new Button(name);
        button.setOnAction(e -> Navigator.goHome(new UserInfo(id, "离线预览", name, role, BigDecimal.ZERO)));
        return button;
    }
}
