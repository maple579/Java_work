package com.campus.client.ui;

import com.campus.client.AppContext;
import com.campus.client.Navigator;
import com.campus.client.net.Net;
import com.campus.common.dto.UserInfo;
import com.campus.common.model.Order;
import com.campus.common.model.OrderItem;
import com.campus.common.protocol.MessageType;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import java.util.List;
import java.util.function.Function;
import java.util.function.ToLongFunction;
import java.util.ArrayList;

/** 各角色页面共用的表格、页头和按钮。 */
public final class DeliveryUi {
    private DeliveryUi() {}

    public static HBox header(String title, Runnable refresh) {
        Label name = new Label(title);
        name.getStyleClass().add("page-title");
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        UserInfo user = AppContext.currentUser();
        Label account = new Label("昵称: " + user.displayName() + "   账号: " + user.username());
        Button logout = button("退出登录", () -> Net.call(MessageType.LOGOUT, null, result -> Navigator.showLogin()));
        HBox header = new HBox(12, name, space, account, button("刷新", refresh), logout);
        header.getStyleClass().add("student-header");
        return header;
    }

    public static Button button(String title, Runnable action) {
        Button button = new Button(title);
        button.setOnAction(event -> action.run());
        return button;
    }

    public static <T> TableColumn<T, String> column(String title, Function<T, String> value) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    public static TableView<Order> orderTable() {
        TableView<Order> table = new TableView<>();
        table.getColumns().add(column("订单编号", Order::orderNo));
        table.getColumns().add(column("店铺", Order::shopName));
        table.getColumns().add(column("收货点", Order::destNodeName));
        table.getColumns().add(column("订单金额", o -> "¥" + o.totalAmount()));
        table.getColumns().add(column("状态", o -> o.status().label()));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("暂无订单"));
        return table;
    }

    /** 以编号恢复选择，避免刷新后把操作按钮指向另一行。 */
    public static <T> void setRows(TableView<T> table, List<T> rows, ToLongFunction<T> id) {
        T selected = table.getSelectionModel().getSelectedItem();
        table.getSelectionModel().clearSelection();
        table.getItems().setAll(rows);
        if (selected == null) return;

        long selectedId = id.applyAsLong(selected);
        for (T row : rows) {
            if (id.applyAsLong(row) == selectedId) {
                table.getSelectionModel().select(row);
                break;
            }
        }
    }

    public static String orderDetails(Order order) {
        if (order == null) return "";
        List<String> items = new ArrayList<>();
        for (OrderItem item : order.items()) {
            items.add(item.productName() + " × " + item.quantity());
        }
        return "订单号  " + order.orderNo() + "\n" + String.join("， ", items)
                + "\n收货点  " + order.destNodeName() + "    ¥" + order.totalAmount();
    }
}
