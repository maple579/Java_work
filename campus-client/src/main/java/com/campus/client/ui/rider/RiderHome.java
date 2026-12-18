package com.campus.client.ui.rider;

import com.campus.client.net.Net;
import com.campus.client.ui.map.MapView;
import com.campus.common.dto.IdReq;
import com.campus.common.dto.MapData;
import com.campus.common.model.Order;
import com.campus.common.model.OrderStatus;
import com.campus.common.path.PathFinders;
import com.campus.common.protocol.MessageType;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.util.List;

import static com.campus.client.ui.merchant.DeliveryUi.*;

/** 骑手首页（负责人 D）。 */
public final class RiderHome extends BorderPane {
    private final TableView<Order> available = orderTable();
    private final TableView<Order> mine = orderTable();
    private MapData map;

    public static Parent create() {
        RiderHome home = new RiderHome();
        Platform.runLater(home::start);
        return home;
    }

    private RiderHome() {
        setTop(header("骑手工作台", this::refresh));
        TabPane tabs = new TabPane(new Tab("可抢订单", orderPane(available, true)),
                new Tab("我的配送", orderPane(mine, false)));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        setCenter(tabs);
    }

    private void start() {
        Net.onPush(MessageType.ORDER_UPDATED, (Order order) -> refresh());
        Net.call(MessageType.GET_MAP, null, (MapData data) -> map = data);
        refresh();
    }

    private VBox orderPane(TableView<Order> table, boolean claim) {
        Label detail = new Label("请选择订单");
        detail.setWrapText(true);
        Button action = button(claim ? "抢单" : "确认送达", () -> act(table, claim));
        action.getStyleClass().add("primary-button");
        Button route = button("查看配送路线", () -> showRoute(table.getSelectionModel().getSelectedItem()));
        action.setDisable(true);
        route.setDisable(true);
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, order) -> {
            detail.setText(orderDetails(order));
            action.setDisable(order == null || order.status() !=
                    (claim ? OrderStatus.WAITING_DELIVERY : OrderStatus.DELIVERING));
            route.setDisable(order == null);
        });
        VBox pane = new VBox(14, table, detail, new HBox(10, action, route));
        pane.setPadding(new Insets(20));
        VBox.setVgrow(table, Priority.ALWAYS);
        return pane;
    }

    private void refresh() {
        Net.call(MessageType.AVAILABLE_ORDERS, null, (List<Order> list) -> setOrders(available, list));
        Net.call(MessageType.MY_DELIVERIES, null, (List<Order> list) -> setOrders(mine, list));
    }

    private void act(TableView<Order> table, boolean claim) {
        Order order = table.getSelectionModel().getSelectedItem();
        if (order == null) return;
        Net.call(claim ? MessageType.CLAIM_ORDER : MessageType.CONFIRM_DELIVERED,
                new IdReq(order.id()), (Order updated) -> refresh(), error -> {
                    refresh();
                    new Alert(Alert.AlertType.WARNING, error).showAndWait();
                });
    }

    private void showRoute(Order order) {
        if (order == null) return;
        if (map == null) {
            new Alert(Alert.AlertType.INFORMATION, "地图尚未加载，请稍后重试").showAndWait();
            return;
        }
        MapView view = new MapView(map);
        view.showPath(PathFinders.create(map).shortestPath(order.pickupNodeId(), order.destNodeId()));
        Stage window = new Stage();
        window.initOwner(getScene().getWindow());
        window.setTitle(order.shopName() + " → " + order.destNodeName());
        ScrollPane scroll = new ScrollPane(view);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        Scene scene = new Scene(scroll, 820, 660);
        scene.getStylesheets().addAll(getScene().getStylesheets());
        window.setScene(scene);
        window.show();
    }
}
