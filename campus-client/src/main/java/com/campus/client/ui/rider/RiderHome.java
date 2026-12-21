package com.campus.client.ui.rider;

import com.campus.client.net.Net;
import com.campus.client.ui.map.MapView;
import com.campus.common.dto.Requests.IdReq;
import com.campus.common.dto.MapData;
import com.campus.common.model.Order;
import com.campus.common.model.OrderStatus;
import com.campus.common.protocol.MessageType;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

import static com.campus.client.ui.DeliveryUi.*;

/** 骑手首页。 */
public final class RiderHome extends BorderPane {
    private final TableView<Order> available = orderTable();
    private final TableView<Order> mine = orderTable();
    private MapData map;

    public static Parent create() {
        return new RiderHome();
    }

    private RiderHome() {
        setTop(header("骑手工作台", this::refresh));
        TabPane tabs = new TabPane(new Tab("可抢订单", orderPane(available, true)),
                new Tab("我的配送", orderPane(mine, false)));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        setCenter(tabs);

        Net.onPush(MessageType.ORDER_UPDATED, (Order order) -> refresh());
        Net.call(MessageType.GET_MAP, null, (MapData data) -> map = data);
        refresh();
    }

    private VBox orderPane(TableView<Order> table, boolean claim) {
        Label detail = new Label();
        detail.setWrapText(true);
        detail.setMinHeight(Region.USE_PREF_SIZE);
        detail.managedProperty().bind(detail.textProperty().isNotEmpty());
        OrderStatus required = claim ? OrderStatus.WAITING_DELIVERY : OrderStatus.DELIVERING;
        Button action = button(claim ? "抢单" : "确认送达", () -> handleOrder(table, claim));
        action.getStyleClass().add("primary-button");
        Button route = button("查看配送路线", () -> showRoute(table.getSelectionModel().getSelectedItem()));
        action.setDisable(true);
        route.setDisable(true);
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, order) -> {
            detail.setText(orderDetails(order));
            action.setDisable(order == null || order.status() != required);
            route.setDisable(order == null);
        });
        VBox pane = new VBox(14, table, detail, new HBox(10, action, route));
        pane.setPadding(new Insets(20));
        VBox.setVgrow(table, Priority.ALWAYS);
        return pane;
    }

    private void refresh() {
        Net.call(MessageType.AVAILABLE_ORDERS, null, (List<Order> list) -> setRows(available, list, Order::id));
        Net.call(MessageType.MY_DELIVERIES, null, (List<Order> list) -> setRows(mine, list, Order::id));
    }

    private void handleOrder(TableView<Order> table, boolean claim) {
        Order order = table.getSelectionModel().getSelectedItem();
        if (order == null) return;
        MessageType type = claim ? MessageType.CLAIM_ORDER : MessageType.CONFIRM_DELIVERED;
        Net.call(type, new IdReq(order.id()), updated -> refresh(), error -> {
            refresh();
            Net.showError(error);
        });
    }

    private void showRoute(Order order) {
        if (order == null) return;
        if (map == null) {
            new Alert(Alert.AlertType.INFORMATION, "地图尚未加载，请稍后重试").showAndWait();
            return;
        }
        MapView.showRoute(getScene(), map, order);
    }
}
