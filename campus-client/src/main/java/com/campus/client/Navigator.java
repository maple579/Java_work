package com.campus.client;

import com.campus.client.net.Net;
import com.campus.client.ui.admin.AdminHome;
import com.campus.client.ui.login.LoginView;
import com.campus.client.ui.merchant.MerchantHome;
import com.campus.client.ui.rider.RiderHome;
import com.campus.client.ui.student.StudentHome;
import com.campus.common.dto.UserInfo;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;

/**
 * 页面切换。各角色首页都是一个返回 Parent 的 create() 方法，内部用 FXML 还是代码布局由负责人决定。
 */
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
        AppContext.setCurrentUser(null);
        show(LoginView.create(), "校园外卖 · 登录");
    }

    /** 登录成功后调用，按角色进入首页。 */
    public static void goHome(UserInfo user) {
        AppContext.setCurrentUser(user);
        String suffix = (ClientApp.isMockMode() ? " [假数据模式]" : "") + " · " + user.displayName();
        switch (user.role()) {
            case STUDENT -> show(StudentHome.create(), "校园外卖 · 学生端" + suffix);
            case MERCHANT -> show(MerchantHome.create(), "校园外卖 · 商家端" + suffix);
            case RIDER -> show(RiderHome.create(), "校园外卖 · 骑手端" + suffix);
            case ADMIN -> show(AdminHome.create(), "校园外卖 · 管理员" + suffix);
        }
    }

    public static void show(Parent root, String title) {
        Net.clearPushListeners();
        Scene scene = new Scene(root);
        URL css = Navigator.class.getResource("/css/campus.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
        stage.setScene(scene);
        stage.setTitle(title);
    }
}
