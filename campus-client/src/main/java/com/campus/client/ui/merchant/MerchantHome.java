package com.campus.client.ui.merchant;

import com.campus.client.net.Net;
import com.campus.common.dto.Requests.IdReq;
import com.campus.common.dto.Requests.SaveProductReq;
import com.campus.common.model.Order;
import com.campus.common.model.OrderStatus;
import com.campus.common.model.Product;
import com.campus.common.protocol.MessageType;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.util.List;

import static com.campus.client.ui.DeliveryUi.*;

/** 商家首页。 */
public final class MerchantHome extends BorderPane {
    private final TableView<Product> products = new TableView<>();
    private final TableView<Order> orders = orderTable();
    private final Label details = new Label();
    private final Button edit = button("修改商品", () -> editProduct(products.getSelectionModel().getSelectedItem()));
    private final Button sale = button("上架 / 下架", this::changeSale);
    private final Button accept = button("接单", () -> handleOrder(MessageType.ACCEPT_ORDER));
    private final Button reject = button("拒单退款", () -> handleOrder(MessageType.REJECT_ORDER));
    private final Button ready = button("确认出餐", () -> handleOrder(MessageType.FINISH_COOKING));

    public static Parent create() {
        return new MerchantHome();
    }

    private MerchantHome() {
        setTop(header("商家工作台", this::refresh));
        TabPane tabs = new TabPane(new Tab("商品管理", productPane()), new Tab("订单处理", orderPane()));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        setCenter(tabs);

        Net.onPush(MessageType.ORDER_UPDATED, (Order order) -> refresh());
        refresh();
    }

    private VBox productPane() {
        products.getColumns().add(column("商品", Product::name));
        products.getColumns().add(column("价格", p -> "¥" + p.price()));
        products.getColumns().add(column("库存", p -> String.valueOf(p.stock())));
        products.getColumns().add(column("状态", p -> p.onSale() ? "已上架" : "已下架"));
        products.setPlaceholder(new Label("暂无商品"));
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
        details.setMinHeight(Region.USE_PREF_SIZE);
        details.managedProperty().bind(details.textProperty().isNotEmpty());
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
        Net.call(MessageType.MY_SHOP_PRODUCTS, null, (List<Product> list) -> setRows(products, list, Product::id));
        Net.call(MessageType.SHOP_ORDERS, null, (List<Order> list) -> setRows(orders, list, Order::id));
    }

    private void editProduct(Product product) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(product == null ? "新增商品" : "修改商品");
        TextField name = new TextField(product == null ? "" : product.name());
        TextField price = new TextField(product == null ? "" : product.price().toPlainString());
        TextField stock = new TextField(product == null ? "" : String.valueOf(product.stock()));
        CheckBox onSale = new CheckBox("上架");
        onSale.setSelected(product == null || product.onSale());
        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(10);
        form.addRow(0, new Label("名称"), name);
        form.addRow(1, new Label("价格"), price);
        form.addRow(2, new Label("库存"), stock);
        form.add(onSale, 1, 3);
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        if (product != null && !products.getItems().contains(product)) {
            Net.showError("商品或库存已变化，请重新打开商品修改");
            return;
        }
        try {
            Long id = product == null ? null : product.id();
            BigDecimal value = new BigDecimal(price.getText());
            int count = Integer.parseInt(stock.getText());
            SaveProductReq req = new SaveProductReq(id, name.getText(), value, count, onSale.isSelected());
            Net.call(MessageType.SAVE_PRODUCT, req, saved -> refresh());
        } catch (NumberFormatException e) {
            Net.showError("价格和库存必须为有效数字");
        }
    }

    private void changeSale() {
        Product p = products.getSelectionModel().getSelectedItem();
        if (p == null) return;
        Net.call(MessageType.SAVE_PRODUCT, new SaveProductReq(p.id(), p.name(), p.price(), p.stock(),
                !p.onSale()), (Product saved) -> refresh());
    }

    private void handleOrder(MessageType type) {
        Order order = orders.getSelectionModel().getSelectedItem();
        if (order == null) return;
        if (type == MessageType.REJECT_ORDER) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "确认拒绝订单并退款？");
            if (alert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        }
        Net.call(type, new IdReq(order.id()), (Order updated) -> refresh());
    }
}
