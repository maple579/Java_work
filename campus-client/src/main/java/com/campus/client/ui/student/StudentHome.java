package com.campus.client.ui.student;

import com.campus.client.AppContext;
import com.campus.client.ClientApp;
import com.campus.client.Navigator;
import com.campus.client.net.Net;
import com.campus.common.dto.MapData;
import com.campus.common.dto.RechargeReq;
import com.campus.common.dto.UserInfo;
import com.campus.common.model.Order;
import com.campus.common.model.OrderStatus;
import com.campus.common.protocol.MessageType;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;

/** 学生首页。点餐和订单页共用顶部的账号、余额和导航。 */
public final class StudentHome extends BorderPane {
    private final UserInfo student = AppContext.currentUser();
    private final Label balance = new Label();
    private final Button rechargeButton = new Button("充值");
    private final Button menuButton = new Button("点餐");
    private final Button ordersButton = new Button("我的订单");
    private final MenuPane menu = new MenuPane(this);
    private final OrdersPane orders = new OrdersPane();

    public static Parent create() {
        StudentHome home = new StudentHome();
        // Navigator 切换页面时会清除上个页面的监听，等切换完成再注册。
        Platform.runLater(home::start);
        return home;
    }

    private StudentHome() {
        getStyleClass().add("student-home");
        Region bowl = new Region();
        bowl.getStyleClass().add("bowl");
        Label title = label("校园点餐", "page-title");
        menuButton.setOnAction(e -> showMenu());
        ordersButton.setOnAction(e -> showOrders());
        Label account = label(student.displayName() + "  ·  " + student.username(), "muted-text");
        account.setMinWidth(0);
        balance.setMinWidth(Region.USE_PREF_SIZE);
        balance.getStyleClass().add("balance");
        showBalance(student);
        rechargeButton.getStyleClass().add("primary-button");
        rechargeButton.setOnAction(e -> new RechargeDialog(getScene().getWindow()).showAndWait().ifPresent(this::recharge));
        Button logout = new Button("退出登录");
        logout.getStyleClass().add("text-button");
        logout.setOnAction(e -> Net.call(MessageType.LOGOUT, null, ignored -> Navigator.showLogin()));
        HBox header = new HBox(10, bowl, title, menuButton, ordersButton, spacer(), account, balance, rechargeButton, logout);
        header.getStyleClass().add("student-header");
        setTop(header);
        showMenu();
    }

    private void start() {
        Net.onPush(MessageType.ORDER_UPDATED, this::orderUpdated);
        Net.call(MessageType.GET_MAP, null, this::setMap);
        refreshBalance();
        menu.loadShops();
    }

    private void setMap(MapData map) {
        menu.setDestinations(map.nodes());
        orders.setMap(map);
    }

    private void showMenu() {
        setCenter(menu);
        menuButton.setDisable(true);
        ordersButton.setDisable(false);
    }

    private void showOrders() {
        ordersButton.setText("我的订单");
        setCenter(orders);
        ordersButton.setDisable(true);
        menuButton.setDisable(false);
        orders.refresh();
    }

    void paid(Order order) {
        refreshBalance();
        orders.select(order);
        showOrders();
    }

    private void orderUpdated(Order order) {
        if (order.studentId() != student.id()) {
            return;
        }
        if (getCenter() == menu) {
            ordersButton.setText("我的订单 · 有更新");
        } else {
            orders.refresh();
        }
        if (order.status() == OrderStatus.REFUNDED) {
            refreshBalance();
            menu.reloadProducts();
        }
    }

    private void recharge(BigDecimal amount) {
        rechargeButton.setDisable(true);
        Net.call(MessageType.RECHARGE, new RechargeReq(amount), (UserInfo user) -> {
            rechargeButton.setDisable(false);
            showBalance(user);
            menu.clearBalanceError();
        }, message -> {
            rechargeButton.setDisable(false);
            Net.showError(message);
        });
    }

    private void refreshBalance() {
        if (ClientApp.isMockMode()) {
            balance.setText("余额  ¥" + StudentMock.balance());
        } else {
            Net.call(MessageType.MY_PROFILE, null, this::showBalance);
        }
    }

    private void showBalance(UserInfo user) {
        if (AppContext.currentUser() == null || AppContext.currentUser().id() != user.id()) return;
        AppContext.setCurrentUser(user);
        balance.setText("余额  ¥" + user.balance());
    }

    // 两个页面共用的排版方法。
    static Label label(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        return label;
    }

    static Region spacer() {
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        return space;
    }

    static ScrollPane scroll(VBox content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("student-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return scroll;
    }
}
