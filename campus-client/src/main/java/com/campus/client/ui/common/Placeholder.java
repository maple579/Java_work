package com.campus.client.ui.common;

import com.campus.client.Navigator;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** 尚未实现的页面先显示这个占位。 */
public final class Placeholder {
    private Placeholder() {
    }

    public static Parent of(String text) {
        Button logout = new Button("退出登录");
        logout.setOnAction(e -> Navigator.showLogin());
        VBox box = new VBox(16, new Label(text), logout);
        box.setAlignment(Pos.CENTER);
        return box;
    }
}
