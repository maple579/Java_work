package com.campus.client;

import com.campus.client.net.Net;
import com.campus.client.ui.merchant.MerchantHome;
import com.campus.client.ui.rider.RiderHome;
import com.campus.client.ui.student.StudentHome;
import com.campus.common.dto.UserInfo;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;

/** 负责登录页和三个角色首页的切换。 */
public final class Navigator {
    private static Stage stage;

    private Navigator() {
    }

    static void init(Stage s) {
        stage = s;
        stage.setWidth(1000);
        stage.setHeight(700);
    }

    public static void showLogin() {
        Net.clearPushListeners();
        AppContext.setCurrentUser(null);
        try {
            show(FXMLLoader.load(Navigator.class.getResource("/login.fxml")), "登录");
        } catch (IOException e) {
            throw new UncheckedIOException("加载登录页失败", e);
        }
    }

    /** 登录成功后调用，按角色进入首页。 */
    public static void goHome(UserInfo user) {
        AppContext.setCurrentUser(user);
        switch (user.role()) {
            case STUDENT -> show(StudentHome.create(), "校园外卖学生端");
            case MERCHANT -> show(MerchantHome.create(), "校园外卖商家端");
            case RIDER -> show(RiderHome.create(), "校园外卖骑手端");
        }
    }

    private static void show(Parent root, String title) {
        Scene scene = new Scene(root);
        scene.getStylesheets().add(Navigator.class.getResource("/css/campus.css").toExternalForm());
        stage.setScene(scene);
        stage.setTitle(title);
    }
}
