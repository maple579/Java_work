package com.campus.client.ui.merchant;

import com.campus.client.net.Net;
import com.campus.common.dto.IdReq;
import com.campus.common.dto.SaveProductReq;
import com.campus.common.model.Order;
import com.campus.common.model.OrderStatus;
import com.campus.common.model.Product;
import com.campus.common.protocol.MessageType;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.util.List;

import static com.campus.client.ui.merchant.DeliveryUi.*;

/** 商家首页（负责人 D）。 */
public final class MerchantHome extends BorderPane {
    private final TableView<Product> products = new TableView<>();
    private final TableView<Order> orders = orderTable();
    private final Label details = new Label("请选择订单");
    private final Button edit = button("修改商品", () -> editProduct(products.getSelectionModel().getSelectedItem()));
    private final Button sale = button("上架 / 下架", this::changeSale);
    private final Button accept = button("接单", () -> act(MessageType.ACCEPT_ORDER));
    private final Button reject = button("拒单退款", () -> act(MessageType.REJECT_ORDER));
    private final Button ready = button("确认出餐", () -> act(MessageType.FINISH_COOKING));

    public static Parent create() {
        MerchantHome home = new MerchantHome();
        Platform.runLater(home::start);
        return home;
    }

    private MerchantHome() {
        setTop(header("商家工作台", this::refresh));
        TabPane tabs = new TabPane(new Tab("商品管理", productPane()), new Tab("订单处理", orderPane()));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        setCenter(tabs);
    }

    private void start() {
        Net.onPush(MessageType.ORDER_UPDATED, (Order order) -> refresh());
        refresh();
    }

    private VBox productPane() {
        products.getColumns().add(column("商品", Product::name));
        products.getColumns().add(column("价格", p -> "¥" + p.price()));
        products.getColumns().add(column("库存", p -> String.valueOf(p.stock())));
        products.getColumns().add(column("状态", p -> p.onSale() ? "已上架" : "已下架"));
        products.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        products.getSelectionModel().selectedItemProperty().addListener((obs, old, p) -> {
            edit.setDisable(p == null);
            sale.setDisable(p == null);
        });
        edit.setDisable(true);
        sale.setDisable(true);
        Button add = button("新增商品", () -> editProduct(null));
        add.getStyleClass().add("primary-button");
        VBox pane = new VBox(14, new HBox(10, add, edit, sale), products);
        VBox.setVgrow(products, Priority.ALWAYS);
        pane.setPadding(new Insets(20));
        return pane;
    }

    private VBox orderPane() {
        details.setWrapText(true);
        orders.getSelectionModel().selectedItemProperty().addListener((obs, old, order) -> select(order));
        select(null);
        VBox pane = new VBox(14, orders, details, new HBox(10, accept, reject, ready));
        VBox.setVgrow(orders, Priority.ALWAYS);
        pane.setPadding(new Insets(20));
        return pane;
    }

    private void select(Order order) {
        details.setText(orderDetails(order));
        boolean waiting = order != null && order.status() == OrderStatus.WAITING_ACCEPT;
        accept.setDisable(!waiting);
        reject.setDisable(!waiting);
        ready.setDisable(order == null || order.status() != OrderStatus.COOKING);
    }

    private void refresh() {
        Net.call(MessageType.MY_SHOP_PRODUCTS, null, (List<Product> list) -> {
            Product selected = products.getSelectionModel().getSelectedItem();
            products.getItems().setAll(list);
            if (selected != null) list.stream().filter(p -> p.id() == selected.id()).findFirst()
                    .ifPresent(p -> products.getSelectionModel().select(p));
        });
        Net.call(MessageType.SHOP_ORDERS, null, (List<Order> list) -> setOrders(orders, list));
    }

    private void editProduct(Product product) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(product == null ? "新增商品" : "修改商品");
        TextField name = new TextField(product == null ? "" : product.name());
        TextField price = new TextField(product == null ? "" : product.price().toPlainString());
        TextField stock = new TextField(product == null ? "" : String.valueOf(product.stock()));
        TextField image = new TextField(product == null || product.imageFile() == null ? "" : product.imageFile());
        CheckBox onSale = new CheckBox("上架");
        onSale.setSelected(product == null || product.onSale());
        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(10);
        form.addRow(0, new Label("名称"), name);
        form.addRow(1, new Label("价格"), price);
        form.addRow(2, new Label("库存"), stock);
        form.addRow(3, new Label("图片文件名"), image);
        form.add(onSale, 1, 4);
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                SaveProductReq req = new SaveProductReq(product == null ? null : product.id(),
                        name.getText(), new BigDecimal(price.getText()), Integer.parseInt(stock.getText()),
                        onSale.isSelected(), image.getText().isBlank() ? null : image.getText());
                Net.call(MessageType.SAVE_PRODUCT, req, (Product saved) -> refresh());
            } catch (NumberFormatException e) {
                new Alert(Alert.AlertType.WARNING, "价格和库存必须为有效数字").showAndWait();
            }
        }
    }

    private void changeSale() {
        Product p = products.getSelectionModel().getSelectedItem();
        if (p == null) return;
        Net.call(MessageType.SAVE_PRODUCT, new SaveProductReq(p.id(), p.name(), p.price(), p.stock(),
                !p.onSale(), p.imageFile()), (Product saved) -> refresh());
    }

    private void act(MessageType type) {
        Order order = orders.getSelectionModel().getSelectedItem();
        if (order == null) return;
        if (type == MessageType.REJECT_ORDER && new Alert(Alert.AlertType.CONFIRMATION,
                "确认拒绝订单并退款？").showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        Net.call(type, new IdReq(order.id()), (Order updated) -> refresh());
    }
}
