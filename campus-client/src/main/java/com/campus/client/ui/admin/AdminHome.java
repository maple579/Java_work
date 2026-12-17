package com.campus.client.ui.admin;

import com.campus.client.Navigator;
import com.campus.client.net.Net;
import com.campus.common.model.Order;
import com.campus.common.model.OrderStatus;
import com.campus.common.protocol.MessageType;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * 管理员首页（负责人 B，任务 B05）：查看全部订单、按状态筛选、搜索、导出 CSV。
 * 界面用代码搭建：上面一排工具栏，下面一张订单表。
 */
public final class AdminHome {
    private static final String ALL = "全部状态";

    private List<Order> allOrders = new ArrayList<>();  // 从服务端拿到的全部订单
    private final TableView<Order> table = new TableView<>();
    private final ComboBox<String> statusBox = new ComboBox<>();
    private final TextField searchField = new TextField();

    public static Parent create() {
        return new AdminHome().build();
    }

    private Parent build() {
        // 工具栏
        statusBox.getItems().add(ALL);
        for (OrderStatus s : OrderStatus.values()) {
            statusBox.getItems().add(s.label());
        }
        statusBox.setValue(ALL);
        statusBox.setOnAction(e -> showFiltered());

        searchField.setPromptText("搜索订单号 / 店铺 / 商品");
        searchField.setOnAction(e -> showFiltered());  // 按回车搜索

        Button refresh = new Button("刷新");
        refresh.setOnAction(e -> loadOrders());
        Button export = new Button("导出 CSV");
        export.setOnAction(e -> exportCsv());
        Button logout = new Button("退出登录");
        logout.setOnAction(e -> Net.call(MessageType.LOGOUT, null, ok -> Navigator.showLogin()));

        HBox toolbar = new HBox(10, statusBox, searchField, refresh, export, logout);
        toolbar.setStyle("-fx-padding: 10;");

        // 订单表：每一列说明“从 Order 里取什么显示”
        addColumn("订单号", o -> o.orderNo());
        addColumn("店铺", o -> o.shopName());
        addColumn("收货地点", o -> o.destNodeName());
        addColumn("商品", o -> OrderCsv.itemsText(o));
        addColumn("金额", o -> "¥" + o.totalAmount());
        addColumn("状态", o -> o.status().label());
        addColumn("下单时间", o -> o.createdAt());
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        BorderPane root = new BorderPane();
        root.setTop(toolbar);
        root.setCenter(table);

        loadOrders();
        return root;
    }

    /** getter 是一个函数：给它一个订单，返回这一格要显示的文字。 */
    private void addColumn(String title, Function<Order, String> getter) {
        TableColumn<Order, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new SimpleStringProperty(getter.apply(cell.getValue())));
        table.getColumns().add(column);
    }

    private void loadOrders() {
        Net.call(MessageType.ADMIN_ORDERS, null, (List<Order> orders) -> {
            allOrders = orders;
            showFiltered();
        });
    }

    /** 按状态和关键字过滤后显示到表格里。 */
    private void showFiltered() {
        String status = statusBox.getValue();
        String keyword = searchField.getText().trim();

        List<Order> result = new ArrayList<>();
        for (Order o : allOrders) {
            boolean statusOk = status.equals(ALL) || o.status().label().equals(status);
            boolean keywordOk = o.orderNo().contains(keyword)
                    || o.shopName().contains(keyword)
                    || OrderCsv.itemsText(o).contains(keyword);
            if (statusOk && keywordOk) {
                result.add(o);
            }
        }
        table.getItems().setAll(result);
    }

    /** 导出表格里当前显示的订单。 */
    private void exportCsv() {
        FileChooser chooser = new FileChooser();
        chooser.setInitialFileName("订单导出.csv");
        File file = chooser.showSaveDialog(table.getScene().getWindow());
        if (file == null) {
            return;  // 用户点了取消
        }
        try {
            OrderCsv.write(file.toPath(), table.getItems());
            new Alert(Alert.AlertType.INFORMATION, "已导出 " + table.getItems().size() + " 个订单").showAndWait();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "导出失败：" + e.getMessage()).showAndWait();
        }
    }
}
