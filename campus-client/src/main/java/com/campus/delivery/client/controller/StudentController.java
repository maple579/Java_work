package com.campus.delivery.client.controller;

import com.campus.delivery.client.ClientApp;
import com.campus.delivery.client.session.SessionContext;
import com.campus.delivery.client.util.UiRequests;
import com.campus.delivery.client.util.UiUtil;
import com.campus.delivery.common.dto.OrderActionRequest;
import com.campus.delivery.common.dto.OrderCreateRequest;
import com.campus.delivery.common.dto.UserProfile;
import com.campus.delivery.common.enums.OrderStatus;
import com.campus.delivery.common.model.Address;
import com.campus.delivery.common.model.Order;
import com.campus.delivery.common.model.Product;
import com.campus.delivery.common.protocol.MessageTypes;
import com.google.gson.reflect.TypeToken;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.lang.reflect.Type;
import java.util.List;

/**
 * 学生端控制器（最小支撑）。主要用于驱动商家/骑手端的完整流程演示。
 */
public class StudentController {

    private static final Type PRODUCT_LIST = new TypeToken<List<Product>>() { }.getType();
    private static final Type ADDRESS_LIST = new TypeToken<List<Address>>() { }.getType();
    private static final Type ORDER_LIST = new TypeToken<List<Order>>() { }.getType();

    @FXML
    private Label userLabel;
    @FXML
    private Label balanceLabel;

    @FXML
    private TableView<Product> productTable;
    @FXML
    private TableColumn<Product, String> productNameColumn;
    @FXML
    private TableColumn<Product, String> productShopColumn;
    @FXML
    private TableColumn<Product, String> productCategoryColumn;
    @FXML
    private TableColumn<Product, String> productPriceColumn;
    @FXML
    private TableColumn<Product, String> productStockColumn;
    @FXML
    private TableColumn<Product, String> productStatusColumn;

    @FXML
    private ComboBox<Address> addressCombo;
    @FXML
    private TextField quantityField;
    @FXML
    private Button orderButton;

    @FXML
    private TableView<Order> orderTable;
    @FXML
    private TableColumn<Order, String> orderNoColumn;
    @FXML
    private TableColumn<Order, String> orderShopColumn;
    @FXML
    private TableColumn<Order, String> orderItemsColumn;
    @FXML
    private TableColumn<Order, String> orderTotalColumn;
    @FXML
    private TableColumn<Order, String> orderStatusColumn;
    @FXML
    private TableColumn<Order, String> orderCreatedColumn;

    @FXML
    private void initialize() {
        initProductTable();
        initOrderTable();
        addressCombo.setPromptText("请选择收货地址");
        addressCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Address address) {
                if (address == null) {
                    return "";
                }
                return (address.getNodeName() == null ? "" : address.getNodeName() + " ")
                        + address.getDetail() + "（" + address.getContactName() + "）";
            }

            @Override
            public Address fromString(String string) {
                return null;
            }
        });
        quantityField.setText("1");

        UserProfile profile = SessionContext.get();
        if (profile != null) {
            userLabel.setText(profile.username);
            balanceLabel.setText("余额：" + UiUtil.money(profile.balance));
        }

        ClientApp.connection().setPushHandler(push -> {
            if (MessageTypes.PUSH_ORDER_EVENT.equals(push.getType())) {
                Platform.runLater(() -> {
                    loadOrders();
                    loadProducts();
                    refreshProfile();
                });
            }
        });

        loadProducts();
        loadAddresses();
        loadOrders();
        refreshProfile();
    }

    private void initProductTable() {
        productTable.setItems(FXCollections.observableArrayList());
        productTable.setPlaceholder(new Label("暂无在售商品"));
        productNameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getName()));
        productShopColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getMerchantName()));
        productCategoryColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getCategoryName()));
        productPriceColumn.setCellValueFactory(cell -> new SimpleStringProperty(UiUtil.money(cell.getValue().getPrice())));
        productStockColumn.setCellValueFactory(cell -> new SimpleStringProperty(String.valueOf(cell.getValue().getStock())));
        productStatusColumn.setCellValueFactory(cell -> new SimpleStringProperty(!cell.getValue().isOnSale() ? "下架" : "在售"));
    }

    private void initOrderTable() {
        orderTable.setItems(FXCollections.observableArrayList());
        orderTable.setPlaceholder(new Label("暂无订单"));
        orderNoColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getOrderNo()));
        orderShopColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getMerchantName()));
        orderItemsColumn.setCellValueFactory(cell -> new SimpleStringProperty(UiUtil.itemsText(cell.getValue())));
        orderTotalColumn.setCellValueFactory(cell -> new SimpleStringProperty(UiUtil.money(cell.getValue().getTotalAmount())));
        orderStatusColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStatus().getLabel()));
        orderCreatedColumn.setCellValueFactory(cell -> new SimpleStringProperty(UiUtil.dateTime(cell.getValue().getCreatedAt())));
    }

    private void loadProducts() {
        UiRequests.<List<Product>>request(MessageTypes.STUDENT_PRODUCT_LIST, null, PRODUCT_LIST,
                list -> productTable.getItems().setAll(list == null ? List.of() : list), this::showError);
    }

    private void loadAddresses() {
        UiRequests.<List<Address>>request(MessageTypes.STUDENT_ADDRESS_LIST, null, ADDRESS_LIST, list -> {
            List<Address> addresses = list == null ? List.of() : list;
            addressCombo.getItems().setAll(addresses);
            addresses.stream().filter(Address::isDefaultAddress).findFirst().ifPresent(addressCombo::setValue);
            if (addressCombo.getValue() == null && !addresses.isEmpty()) {
                addressCombo.getSelectionModel().selectFirst();
            }
        }, this::showError);
    }

    private void loadOrders() {
        UiRequests.<List<Order>>request(MessageTypes.STUDENT_ORDER_LIST, null, ORDER_LIST,
                list -> orderTable.getItems().setAll(list == null ? List.of() : list), this::showError);
    }

    private void refreshProfile() {
        UiRequests.request(MessageTypes.AUTH_ME, null, UserProfile.class, profile -> {
            if (profile == null) {
                return;
            }
            SessionContext.set(profile);
            userLabel.setText(profile.username);
            balanceLabel.setText("余额：" + UiUtil.money(profile.balance));
        }, ignored -> { });
    }

    @FXML
    private void onOrder() {
        Product product = productTable.getSelectionModel().getSelectedItem();
        if (product == null) {
            showError("请先选择商品");
            return;
        }
        Address address = addressCombo.getValue();
        if (address == null) {
            showError("请选择收货地址");
            return;
        }
        int quantity;
        try {
            quantity = Integer.parseInt(quantityField.getText() == null ? "1" : quantityField.getText().trim());
        } catch (NumberFormatException e) {
            showError("数量必须是正整数");
            return;
        }
        if (quantity <= 0) {
            showError("数量必须是正整数");
            return;
        }

        OrderCreateRequest createRequest = new OrderCreateRequest();
        createRequest.productId = product.getId();
        createRequest.quantity = quantity;
        createRequest.addressId = address.getId();
        orderButton.setDisable(true);
        UiRequests.request(MessageTypes.STUDENT_ORDER_CREATE, createRequest, Order.class, order -> {
            OrderActionRequest payRequest = new OrderActionRequest(order.getOrderNo());
            UiRequests.request(MessageTypes.STUDENT_ORDER_PAY, payRequest, Order.class, paid -> {
                orderButton.setDisable(false);
                UiUtil.showInfo("订单 " + paid.getOrderNo() + " 支付成功，等待商家接单");
                loadOrders();
                loadProducts();
                refreshProfile();
            }, error -> {
                orderButton.setDisable(false);
                showError("订单已创建，但支付失败：" + error + "\n可在“我的订单”中稍后处理");
                loadOrders();
                loadProducts();
                refreshProfile();
            });
        }, error -> {
            orderButton.setDisable(false);
            showError(error);
        });
    }

    @FXML
    private void onRefreshOrders() {
        loadOrders();
    }

    @FXML
    private void onConfirmReceipt() {
        Order order = orderTable.getSelectionModel().getSelectedItem();
        if (order == null) {
            showError("请先选择订单");
            return;
        }
        if (order.getStatus() != OrderStatus.DELIVERED) {
            showError("只有已送达订单可以确认收货");
            return;
        }
        if (!UiUtil.confirm("确认已收到订单 " + order.getOrderNo() + " 的商品？")) {
            return;
        }
        UiRequests.request(MessageTypes.STUDENT_ORDER_CONFIRM, new OrderActionRequest(order.getOrderNo()), Order.class,
                updated -> {
                    UiUtil.showInfo("已确认收货，订单完成");
                    loadOrders();
                    refreshProfile();
                }, this::showError);
    }

    @FXML
    private void onCancelOrder() {
        Order order = orderTable.getSelectionModel().getSelectedItem();
        if (order == null) {
            showError("请先选择订单");
            return;
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            showError("只有待支付订单可以取消");
            return;
        }
        UiRequests.action(MessageTypes.STUDENT_ORDER_CANCEL, new OrderActionRequest(order.getOrderNo()), () -> {
            UiUtil.showInfo("订单已取消");
            loadOrders();
        }, this::showError);
    }

    @FXML
    private void onLogout() {
        ClientApp.logout();
    }

    private void showError(String message) {
        UiUtil.showError(message);
    }
}
