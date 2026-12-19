package com.campus.client.ui.student;

import com.campus.client.net.Net;
import com.campus.common.dto.CartLine;
import com.campus.common.dto.IdReq;
import com.campus.common.dto.PlaceOrderReq;
import com.campus.common.model.MapNode;
import com.campus.common.model.Order;
import com.campus.common.model.Product;
import com.campus.common.model.Shop;
import com.campus.common.protocol.MessageType;
import javafx.beans.Observable;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.campus.client.ui.student.StudentHome.label;
import static com.campus.client.ui.student.StudentHome.scroll;
import static com.campus.client.ui.student.StudentHome.spacer;

/** 左边选餐，右边核对购物车并支付。 */
class MenuPane extends HBox {
    private final StudentHome home;
    private final ComboBox<String> shopBox = new ComboBox<>();
    private final TextField search = new TextField();
    private final ComboBox<String> sort = new ComboBox<>();
    private final VBox menuRows = new VBox();
    private final VBox cartRows = new VBox();
    private final ComboBox<String> destination = new ComboBox<>();
    private final Label total = label("¥0.00", "price");
    private final Label error = label("", "error-text");
    private final Button pay = new Button("下单并支付");
    private final Button clear = new Button("清空");

    private List<Shop> shops;
    private List<MapNode> nodes;
    private List<Product> products = List.of();
    private final Map<Long, ShoppingCart> carts = new HashMap<>();
    private ShoppingCart cart;
    private Shop shop;

    MenuPane(StudentHome home) {
        this.home = home;
        getStyleClass().add("student-content");
        VBox menu = buildMenu();
        HBox.setHgrow(menu, Priority.ALWAYS);
        getChildren().addAll(menu, buildCart());
    }

    private VBox buildMenu() {
        shopBox.getStyleClass().add("shop-picker");
        shopBox.setPromptText("选择商家");
        shopBox.getSelectionModel().selectedIndexProperty().addListener((obs, old, index) -> {
            if (index.intValue() >= 0) changeShop(index.intValue());
        });
        search.setPromptText("搜索商品名称");
        search.textProperty().addListener(this::filterChanged);
        HBox.setHgrow(search, Priority.ALWAYS);
        sort.getItems().addAll("默认排序", "价格从低到高", "价格从高到低");
        sort.getSelectionModel().selectFirst();
        sort.valueProperty().addListener(this::filterChanged);
        Button refresh = new Button("刷新");
        refresh.getStyleClass().add("text-button");
        refresh.setOnAction(this::refreshMenu);
        HBox title = new HBox(shopBox, spacer(), refresh);
        title.getStyleClass().add("student-row");
        VBox panel = new VBox(12, title, new HBox(10, search, sort), scroll(menuRows));
        panel.getStyleClass().add("card");
        return panel;
    }

    private VBox buildCart() {
        clear.getStyleClass().add("text-button");
        clear.setDisable(true);
        clear.setOnAction(this::clearCart);
        HBox title = new HBox(label("购物车", "section-title"), spacer(), clear);
        title.getStyleClass().add("student-row");
        ScrollPane list = scroll(cartRows);
        list.setFitToHeight(true);
        destination.setPromptText("请选择收货地点");
        destination.setMaxWidth(Double.MAX_VALUE);
        HBox amounts = new HBox(new Label("合计"), spacer(), total);
        amounts.getStyleClass().add("student-row");
        pay.getStyleClass().add("primary-button");
        pay.setMaxWidth(Double.MAX_VALUE);
        pay.setDisable(true);
        pay.setOnAction(this::submit);
        error.setWrapText(true);
        VBox panel = new VBox(12, title, list, new Label("收货地点"), destination, amounts, error, pay);
        panel.getStyleClass().addAll("card", "cart-panel");
        panel.setMinWidth(300);
        panel.setPrefWidth(325);
        return panel;
    }

    void setDestinations(List<MapNode> places) {
        nodes = places;
        for (MapNode node : places) {
            destination.getItems().add(node.name());
        }
    }

    void loadShops() {
        setDisable(true);
        Net.call(MessageType.LIST_SHOPS, null, this::showShops, this::loadFailed);
    }

    private void showShops(List<Shop> result) {
        setDisable(false);
        shops = result;
        shopBox.getSelectionModel().clearSelection();
        shopBox.getItems().clear();
        int selected = 0;
        for (Shop item : shops) {
            if (shop != null && shop.id() == item.id()) selected = shopBox.getItems().size();
            shopBox.getItems().add(item.name());
        }
        if (shops.isEmpty()) {
            shop = null;
            products = List.of();
            cartRows.getChildren().clear();
            total.setText("¥0.00");
            pay.setDisable(true);
            clear.setDisable(true);
            menuRows.getChildren().setAll(new Label("暂无营业商家，商家开店后请点击刷新"));
        } else {
            shopBox.getSelectionModel().select(selected);
        }
    }

    private void changeShop(int index) {
        shop = shops.get(index);
        cart = carts.computeIfAbsent(shop.id(), id -> new ShoppingCart());
        products = List.of();
        search.clear();
        menuRows.getChildren().clear();
        cartRows.getChildren().clear();
        total.setText("¥0.00");
        clear.setDisable(true);
        pay.setDisable(true);
        error.setText("");
        reloadProducts();
    }

    private void refreshMenu(ActionEvent event) {
        error.setText("");
        loadShops();
    }

    void reloadProducts() {
        if (shop == null || isDisable()) {
            return;
        }
        setDisable(true);
        Net.call(MessageType.LIST_PRODUCTS, new IdReq(shop.id()), this::showProducts, this::loadFailed);
    }

    private void loadFailed(String message) {
        setDisable(false);
        error.setText(message);
    }

    private void showProducts(List<Product> result) {
        products = result;
        cart.setMenu(products);
        setDisable(false);
        render();
    }

    private void filterChanged(Observable field) {
        renderMenu();
    }

    static List<Product> filter(List<Product> products, String name, int sortIndex) {
        List<Product> result = new ArrayList<>();
        String keyword = name.trim();
        for (Product product : products) {
            if (product.onSale() && product.name().contains(keyword)) {
                result.add(product);
            }
        }
        if (sortIndex != 0) {
            var byPrice = Comparator.comparing(Product::price);
            result.sort(sortIndex == 2 ? byPrice.reversed() : byPrice);
        }
        return result;
    }

    private void renderMenu() {
        List<Product> visible = filter(products, search.getText(), sort.getSelectionModel().getSelectedIndex());
        menuRows.getChildren().clear();
        if (visible.isEmpty()) {
            menuRows.getChildren().add(label("没有找到商品", "muted-text"));
        }
        for (Product product : visible) {
            Label name = label(product.name(), "product-name");
            Label stock = label("库存 " + product.stock(), "muted-text");
            Button add = addButton(product, "加入购物车");
            if (product.stock() == 0) {
                add.setText("已售罄");
            }
            HBox row = new HBox(20, new VBox(4, name, stock), spacer(), label("¥" + product.price(), "price"), add);
            row.getStyleClass().addAll("student-row", "menu-item-row");
            menuRows.getChildren().add(row);
        }
    }

    private void render() {
        renderMenu();
        cartRows.getChildren().clear();
        for (Product product : products) {
            int count = cart.quantity(product);
            if (count == 0) {
                continue;
            }
            Button minus = new Button("−");
            minus.setUserData(product);
            minus.setOnAction(this::subtract);
            VBox info = new VBox(4, new Label(product.name()), label("¥" + product.price(), "muted-text"));
            HBox row = new HBox(8, info, spacer(), minus, new Label(String.valueOf(count)), addButton(product, "+"));
            row.getStyleClass().addAll("student-row", "cart-item-row");
            cartRows.getChildren().add(row);
        }
        boolean empty = cartRows.getChildren().isEmpty();
        if (empty) {
            Region basket = new Region();
            basket.getStyleClass().add("basket");
            VBox hint = new VBox(12, basket, label("购物车还是空的", "muted-text"));
            hint.getStyleClass().add("empty-cart");
            VBox.setVgrow(hint, Priority.ALWAYS);
            cartRows.getChildren().add(hint);
        }
        total.setText("¥" + cart.total().setScale(2));
        clear.setDisable(empty);
        pay.setDisable(empty);
    }

    // 按钮记住它所在行的商品，所有加号共用同一个处理方法。
    private Button addButton(Product product, String text) {
        Button button = new Button(text);
        button.setUserData(product);
        button.setOnAction(this::add);
        button.setDisable(cart.quantity(product) >= product.stock());
        return button;
    }

    private void add(ActionEvent event) {
        Button button = (Button) event.getSource();
        cart.add((Product) button.getUserData());
        error.setText("");
        render();
    }

    private void subtract(ActionEvent event) {
        Button button = (Button) event.getSource();
        cart.subtract((Product) button.getUserData());
        error.setText("");
        render();
    }

    private void clearCart(ActionEvent event) {
        cart.clear();
        error.setText("");
        render();
    }

    private void submit(ActionEvent event) {
        int index = destination.getSelectionModel().getSelectedIndex();
        if (index < 0) {
            error.setText("请先选择收货地点");
            return;
        }
        // 选餐期间商家可能改价或下架。金额或数量变了就先让学生重新核对。
        setDisable(true);
        Net.call(MessageType.LIST_PRODUCTS, new IdReq(shop.id()), this::checkCart, this::loadFailed);
    }

    private void checkCart(List<Product> latest) {
        BigDecimal oldTotal = cart.total();
        List<CartLine> oldLines = cart.lines();
        showProducts(latest);
        if (!oldLines.equals(cart.lines()) || oldTotal.compareTo(cart.total()) != 0) {
            error.setText("商品已变动，请核对购物车后再支付");
            return;
        }
        int index = destination.getSelectionModel().getSelectedIndex();
        PlaceOrderReq request = new PlaceOrderReq(shop.id(), nodes.get(index).id(), cart.lines());
        setDisable(true);
        Net.call(MessageType.PLACE_ORDER, request, this::paid, this::paymentFailed);
    }

    private void paid(Order order) {
        setDisable(false);
        cart.clear();
        error.setText("");
        render();
        reloadProducts();
        home.paid(order);
    }

    void clearBalanceError() {
        if ("余额不足".equals(error.getText())) {
            error.setText("");
        }
    }

    private void paymentFailed(String message) {
        setDisable(false);
        error.setText(message);
        reloadProducts();
    }
}
