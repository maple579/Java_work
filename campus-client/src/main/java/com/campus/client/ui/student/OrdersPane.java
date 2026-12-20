package com.campus.client.ui.student;

import com.campus.client.net.Net;
import com.campus.client.ui.map.MapView;
import com.campus.common.dto.IdReq;
import com.campus.common.dto.MapData;
import com.campus.common.model.Order;
import com.campus.common.model.OrderItem;
import com.campus.common.model.OrderStatus;
import com.campus.common.path.PathFinders;
import com.campus.common.path.PathResult;
import com.campus.common.protocol.MessageType;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.List;

import static com.campus.client.ui.student.StudentHome.label;
import static com.campus.client.ui.student.StudentHome.scroll;
import static com.campus.client.ui.student.StudentHome.spacer;

/** 按订单编号保留选中位置，收到推送后仍然看同一笔订单。 */
class OrdersPane extends HBox {
    private final VBox history = new VBox(8);
    private final VBox detail = new VBox(16);
    private final Button route = new Button("查看配送路线");
    private final Button confirm = new Button("确认收货");
    private final Label error = label("", "error-text");
    private MapData map;
    private Order selected;

    OrdersPane() {
        getStyleClass().add("student-content");
        VBox left = new VBox(16, label("我的订单", "section-title"), scroll(history));
        left.getStyleClass().add("card");
        left.setPrefWidth(330);
        left.setMinWidth(280);
        route.setDisable(true);
        route.setOnAction(this::showRoute);
        confirm.getStyleClass().add("primary-button");
        confirm.setOnAction(this::confirmReceipt);
        VBox right = new VBox(scroll(detail));
        right.getStyleClass().add("card");
        HBox.setHgrow(right, Priority.ALWAYS);
        getChildren().addAll(left, right);
    }

    void setMap(MapData data) {
        map = data;
        route.setDisable(false);
    }

    void refresh() {
        Net.call(MessageType.MY_ORDERS, null, this::showOrders);
    }

    private void showOrders(List<Order> orders) {
        history.getChildren().clear();
        if (orders.isEmpty()) {
            history.getChildren().add(label("还没有订单", "muted-text"));
            detail.getChildren().setAll(label("下单后可以在这里查看进度", "muted-text"));
            return;
        }
        Order current = orders.getFirst();
        for (Order order : orders) {
            if (selected != null && order.id() == selected.id()) {
                current = order;
            }
            Button button = new Button(order.shopName() + "    " + order.status().label()
                    + "\n" + order.createdAt() + "    ¥" + order.totalAmount());
            button.getStyleClass().add("order-button");
            button.setMaxWidth(Double.MAX_VALUE);
            button.setUserData(order);
            button.setOnAction(this::openOrder);
            history.getChildren().add(button);
        }
        select(current);
    }

    private void openOrder(ActionEvent event) {
        Button button = (Button) event.getSource();
        select((Order) button.getUserData());
    }

    void select(Order order) {
        selected = order;
        for (Node row : history.getChildren()) {
            Order item = (Order) row.getUserData();
            row.setDisable(item != null && item.id() == order.id());
        }
        Label status = label(order.status().label(), "status-badge");
        HBox title = new HBox(label(order.shopName(), "section-title"), spacer(), status);
        title.getStyleClass().add("student-row");
        Label number = label("订单号  " + order.orderNo(), "muted-text");
        number.setWrapText(true);
        detail.getChildren().setAll(title, number, new Label("下单时间    " + order.createdAt()),
                new Label("收货地点    " + order.destNodeName()), new Separator());
        for (OrderItem item : order.items()) {
            Label price = label("¥" + item.unitPrice() + "  ×  " + item.quantity(), "muted-text");
            detail.getChildren().add(new HBox(16, new Label(item.productName()), spacer(), price,
                    new Label("¥" + item.subtotal())));
        }
        HBox sum = new HBox(new Label("订单金额"), spacer(), label("¥" + order.totalAmount(), "price"));
        sum.getStyleClass().add("student-row");
        confirm.setDisable(order.status() != OrderStatus.DELIVERED);
        error.setText("");
        detail.getChildren().addAll(new Separator(), sum, new HBox(12, route, confirm), error);
    }

    private void confirmReceipt(ActionEvent event) {
        confirm.setDisable(true);
        Net.call(MessageType.CONFIRM_RECEIPT, new IdReq(selected.id()), this::confirmed, this::confirmFailed);
    }

    private void confirmed(Order order) {
        refresh();
    }

    private void confirmFailed(String message) {
        error.setText(message);
        confirm.setDisable(selected.status() != OrderStatus.DELIVERED);
    }

    private void showRoute(ActionEvent event) {
        PathResult path = PathFinders.create(map).shortestPath(selected.pickupNodeId(), selected.destNodeId());
        MapView view = new MapView(map);
        view.showPath(path);
        Stage window = new Stage();
        window.initOwner(getScene().getWindow());
        window.setTitle(selected.shopName() + " 至 " + selected.destNodeName());
        ScrollPane scroll = new ScrollPane(view);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        Scene scene = new Scene(scroll, 820, 660);
        scene.getStylesheets().addAll(getScene().getStylesheets());
        window.setScene(scene);
        window.show();
    }
}
