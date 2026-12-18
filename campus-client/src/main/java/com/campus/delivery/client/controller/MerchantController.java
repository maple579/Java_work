package com.campus.delivery.client.controller;

import com.campus.delivery.client.ClientApp;
import com.campus.delivery.client.component.ProductEditDialog;
import com.campus.delivery.client.util.UiRequests;
import com.campus.delivery.client.util.UiUtil;
import com.campus.delivery.common.dto.CategorySaveRequest;
import com.campus.delivery.common.dto.IdRequest;
import com.campus.delivery.common.dto.MerchantStats;
import com.campus.delivery.common.dto.OrderActionRequest;
import com.campus.delivery.common.dto.ProductIdRequest;
import com.campus.delivery.common.dto.ProductSaveRequest;
import com.campus.delivery.common.dto.ProductStatusRequest;
import com.campus.delivery.common.dto.ShopUpdateRequest;
import com.campus.delivery.common.dto.StockUpdateRequest;
import com.campus.delivery.common.enums.OrderStatus;
import com.campus.delivery.common.model.Category;
import com.campus.delivery.common.model.Merchant;
import com.campus.delivery.common.model.Order;
import com.campus.delivery.common.model.Product;
import com.campus.delivery.common.protocol.MessageTypes;
import com.google.gson.reflect.TypeToken;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.io.File;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * 商家端控制器：D01 店铺与营业状态、D02 商品与分类、D03 图片、D04 库存、D05 订单处理、D06 统计。
 */
public class MerchantController {

    private static final Type ORDER_LIST = new TypeToken<List<Order>>() { }.getType();
    private static final Type PRODUCT_LIST = new TypeToken<List<Product>>() { }.getType();
    private static final Type CATEGORY_LIST = new TypeToken<List<Category>>() { }.getType();

    @FXML
    private Label shopNameLabel;
    @FXML
    private Label openLabel;

    @FXML
    private TableView<Order> orderTable;
    @FXML
    private TableColumn<Order, String> orderNoColumn;
    @FXML
    private TableColumn<Order, String> orderItemsColumn;
    @FXML
    private TableColumn<Order, String> orderTotalColumn;
    @FXML
    private TableColumn<Order, String> orderStatusColumn;
    @FXML
    private TableColumn<Order, String> orderAddressColumn;
    @FXML
    private TableColumn<Order, String> orderCreatedColumn;

    @FXML
    private TableView<Product> productTable;
    @FXML
    private TableColumn<Product, String> productNameColumn;
    @FXML
    private TableColumn<Product, String> productCategoryColumn;
    @FXML
    private TableColumn<Product, String> productPriceColumn;
    @FXML
    private TableColumn<Product, String> productStockColumn;
    @FXML
    private TableColumn<Product, String> productOnSaleColumn;
    @FXML
    private TableColumn<Product, String> productImageColumn;

    @FXML
    private TextField shopNameField;
    @FXML
    private CheckBox openCheckBox;
    @FXML
    private Label pickupNodeLabel;
    @FXML
    private Label statsLabel;

    private final List<Category> categories = new ArrayList<>();

    @FXML
    private void initialize() {
        initOrderTable();
        initProductTable();

        ClientApp.connection().setPushHandler(push -> {
            if (MessageTypes.PUSH_ORDER_EVENT.equals(push.getType())) {
                Platform.runLater(() -> {
                    loadOrders();
                    loadStats();
                });
            }
        });

        loadShop();
        loadCategories();
        loadProducts();
        loadOrders();
        loadStats();
    }

    private void initOrderTable() {
        orderTable.setItems(FXCollections.observableArrayList());
        orderTable.setPlaceholder(new Label("暂无订单"));
        orderNoColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getOrderNo()));
        orderItemsColumn.setCellValueFactory(cell -> new SimpleStringProperty(UiUtil.itemsText(cell.getValue())));
        orderTotalColumn.setCellValueFactory(cell -> new SimpleStringProperty(UiUtil.money(cell.getValue().getTotalAmount())));
        orderStatusColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStatus().getLabel()));
        orderAddressColumn.setCellValueFactory(cell -> {
            Order order = cell.getValue();
            return new SimpleStringProperty(order.getAddressDetail() + " / " + order.getAddressContact()
                    + " " + order.getAddressPhone());
        });
        orderCreatedColumn.setCellValueFactory(cell -> new SimpleStringProperty(UiUtil.dateTime(cell.getValue().getCreatedAt())));
    }

    private void initProductTable() {
        productTable.setItems(FXCollections.observableArrayList());
        productTable.setPlaceholder(new Label("暂无商品"));
        productNameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getName()));
        productCategoryColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getCategoryName()));
        productPriceColumn.setCellValueFactory(cell -> new SimpleStringProperty(UiUtil.money(cell.getValue().getPrice())));
        productStockColumn.setCellValueFactory(cell -> new SimpleStringProperty(String.valueOf(cell.getValue().getStock())));
        productOnSaleColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().isOnSale() ? "上架" : "下架"));
        productImageColumn.setCellValueFactory(cell -> {
            String path = cell.getValue().getImagePath();
            boolean hasImage = path != null && !path.isBlank() && new File(path).isFile();
            return new SimpleStringProperty(hasImage ? "有图" : "缺图");
        });
    }

    private void loadShop() {
        UiRequests.request(MessageTypes.MERCHANT_SHOP_GET, null, Merchant.class, shop -> {
            if (shop == null) {
                return;
            }
            shopNameLabel.setText(shop.getShopName());
            openLabel.setText(shop.isOpen() ? "营业中" : "休息中");
            shopNameField.setText(shop.getShopName());
            openCheckBox.setSelected(shop.isOpen());
            pickupNodeLabel.setText("取餐点节点编号：" + shop.getPickupNodeId());
        }, this::showError);
    }

    private void loadCategories() {
        UiRequests.<List<Category>>request(MessageTypes.MERCHANT_CATEGORY_LIST, null, CATEGORY_LIST, list -> {
            categories.clear();
            if (list != null) {
                categories.addAll(list);
            }
        }, this::showError);
    }

    private void loadProducts() {
        UiRequests.<List<Product>>request(MessageTypes.MERCHANT_PRODUCT_LIST, null, PRODUCT_LIST,
                list -> productTable.getItems().setAll(list == null ? List.of() : list), this::showError);
    }

    private void loadOrders() {
        UiRequests.<List<Order>>request(MessageTypes.MERCHANT_ORDER_LIST, null, ORDER_LIST,
                list -> orderTable.getItems().setAll(list == null ? List.of() : list), this::showError);
    }

    private void loadStats() {
        UiRequests.request(MessageTypes.MERCHANT_STATS, null, MerchantStats.class, stats -> {
            if (stats == null) {
                return;
            }
            statsLabel.setText("已完成订单数：" + stats.completedOrderCount
                    + "\n商品营业额（不含配送费）：￥" + UiUtil.money(stats.turnover)
                    + "\n已完成订单总额（含配送费）：￥" + UiUtil.money(stats.totalAmountTotal));
        }, this::showError);
    }

    @FXML
    private void onSaveShop() {
        String shopName = shopNameField.getText() == null ? "" : shopNameField.getText().trim();
        if (shopName.isEmpty()) {
            showError("店铺名称不能为空");
            return;
        }
        ShopUpdateRequest request = new ShopUpdateRequest();
        request.shopName = shopName;
        request.open = openCheckBox.isSelected();
        UiRequests.request(MessageTypes.MERCHANT_SHOP_UPDATE, request, Merchant.class, shop -> {
            UiUtil.showInfo("店铺设置已保存");
            loadShop();
        }, this::showError);
    }

    @FXML
    private void onAcceptOrder() {
        Order order = orderTable.getSelectionModel().getSelectedItem();
        if (order == null) {
            showError("请先选择订单");
            return;
        }
        if (order.getStatus() != OrderStatus.PENDING_ACCEPT && order.getStatus() != OrderStatus.PREPARING) {
            showError("只有待接单订单可以接单");
            return;
        }
        UiRequests.request(MessageTypes.MERCHANT_ORDER_ACCEPT, new OrderActionRequest(order.getOrderNo()), Order.class,
                updated -> {
                    UiUtil.showInfo("已接单：" + updated.getOrderNo());
                    loadOrders();
                    loadStats();
                }, this::showError);
    }

    @FXML
    private void onRejectOrder() {
        Order order = orderTable.getSelectionModel().getSelectedItem();
        if (order == null) {
            showError("请先选择订单");
            return;
        }
        if (order.getStatus() != OrderStatus.PENDING_ACCEPT) {
            showError("只有待接单订单可以拒单");
            return;
        }
        if (!UiUtil.confirm("拒单后将退回学生余额并恢复库存，确认拒单？")) {
            return;
        }
        UiRequests.request(MessageTypes.MERCHANT_ORDER_REJECT, new OrderActionRequest(order.getOrderNo()), Order.class,
                updated -> {
                    UiUtil.showInfo("已拒单并退款：" + updated.getOrderNo());
                    loadOrders();
                    loadStats();
                }, this::showError);
    }

    @FXML
    private void onPrepareOrder() {
        Order order = orderTable.getSelectionModel().getSelectedItem();
        if (order == null) {
            showError("请先选择订单");
            return;
        }
        if (order.getStatus() != OrderStatus.PREPARING && order.getStatus() != OrderStatus.PENDING_DELIVERY) {
            showError("只有制作中订单可以出餐");
            return;
        }
        UiRequests.request(MessageTypes.MERCHANT_ORDER_PREPARE, new OrderActionRequest(order.getOrderNo()), Order.class,
                updated -> {
                    UiUtil.showInfo("已出餐，订单进入待配送：" + updated.getOrderNo());
                    loadOrders();
                    loadStats();
                }, this::showError);
    }

    @FXML
    private void onRefreshOrders() {
        loadOrders();
        loadStats();
    }

    @FXML
    private void onRefreshStats() {
        loadStats();
    }

    @FXML
    private void onNewProduct() {
        if (categories.isEmpty()) {
            showError("请先创建商品分类");
            return;
        }
        ProductSaveRequest request = ProductEditDialog.show(ClientApp.stage(), null, categories);
        if (request == null) {
            return;
        }
        UiRequests.request(MessageTypes.MERCHANT_PRODUCT_SAVE, request, Product.class, product -> {
            UiUtil.showInfo("商品已新增");
            loadProducts();
        }, this::showError);
    }

    @FXML
    private void onEditProduct() {
        Product product = productTable.getSelectionModel().getSelectedItem();
        if (product == null) {
            showError("请先选择商品");
            return;
        }
        if (categories.isEmpty()) {
            showError("请先创建商品分类");
            return;
        }
        ProductSaveRequest request = ProductEditDialog.show(ClientApp.stage(), product, categories);
        if (request == null) {
            return;
        }
        UiRequests.request(MessageTypes.MERCHANT_PRODUCT_SAVE, request, Product.class, saved -> {
            UiUtil.showInfo("商品已保存");
            loadProducts();
        }, this::showError);
    }

    @FXML
    private void onDeleteProduct() {
        Product product = productTable.getSelectionModel().getSelectedItem();
        if (product == null) {
            showError("请先选择商品");
            return;
        }
        if (!UiUtil.confirm("确认删除商品“" + product.getName() + "”？历史订单明细会保留快照。")) {
            return;
        }
        UiRequests.action(MessageTypes.MERCHANT_PRODUCT_DELETE, new ProductIdRequest(product.getId()), () -> {
            UiUtil.showInfo("商品已删除");
            loadProducts();
        }, this::showError);
    }

    @FXML
    private void onToggleOnSale() {
        Product product = productTable.getSelectionModel().getSelectedItem();
        if (product == null) {
            showError("请先选择商品");
            return;
        }
        ProductStatusRequest request = new ProductStatusRequest(product.getId(), !product.isOnSale());
        UiRequests.request(MessageTypes.MERCHANT_PRODUCT_ON_SALE, request, Product.class, updated -> {
            UiUtil.showInfo(updated.isOnSale() ? "商品已上架" : "商品已下架");
            loadProducts();
        }, this::showError);
    }

    @FXML
    private void onAdjustStock() {
        Product product = productTable.getSelectionModel().getSelectedItem();
        if (product == null) {
            showError("请先选择商品");
            return;
        }
        TextInputDialog dialog = new TextInputDialog(String.valueOf(product.getStock()));
        dialog.initOwner(ClientApp.stage());
        dialog.setTitle("调整库存");
        dialog.setHeaderText("商品：" + product.getName());
        dialog.setContentText("新的库存数量（不能为负数）：");
        dialog.showAndWait().ifPresent(text -> {
            int stock;
            try {
                stock = Integer.parseInt(text.trim());
            } catch (NumberFormatException e) {
                showError("库存必须是非负整数");
                return;
            }
            if (stock < 0) {
                showError("库存不能为负数");
                return;
            }
            UiRequests.request(MessageTypes.MERCHANT_STOCK_UPDATE, new StockUpdateRequest(product.getId(), stock),
                    Product.class, updated -> {
                        UiUtil.showInfo("库存已更新为 " + updated.getStock());
                        loadProducts();
                    }, this::showError);
        });
    }

    @FXML
    private void onRefreshProducts() {
        loadCategories();
        loadProducts();
    }

    @FXML
    private void onManageCategories() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(ClientApp.stage());
        dialog.setTitle("分类管理");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        ListView<Category> listView = new ListView<>();
        listView.setPrefHeight(280);
        listView.setPrefWidth(420);
        listView.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(Category item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName() + "（排序 " + item.getSortOrder() + "）");
            }
        });
        listView.getItems().setAll(categories);

        TextField nameField = new TextField();
        nameField.setPromptText("分类名称");
        TextField sortField = new TextField("0");
        sortField.setPrefWidth(60);

        Button addButton = new Button("新增");
        Button updateButton = new Button("保存修改");
        Button deleteButton = new Button("删除");

        listView.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> {
            if (selected != null) {
                nameField.setText(selected.getName());
                sortField.setText(String.valueOf(selected.getSortOrder()));
            }
        });

        Runnable reloadList = () -> UiRequests.<List<Category>>request(MessageTypes.MERCHANT_CATEGORY_LIST, null, CATEGORY_LIST, list -> {
            categories.clear();
            if (list != null) {
                categories.addAll(list);
            }
            listView.getItems().setAll(categories);
            loadProducts();
        }, this::showError);

        addButton.setOnAction(event -> {
            Integer sort = parseSortOrder(sortField.getText());
            if (nameField.getText() == null || nameField.getText().isBlank() || sort == null) {
                showError("分类名称不能为空，排序必须为整数");
                return;
            }
            CategorySaveRequest request = new CategorySaveRequest();
            request.name = nameField.getText().trim();
            request.sortOrder = sort;
            UiRequests.request(MessageTypes.MERCHANT_CATEGORY_SAVE, request, Category.class, saved -> {
                UiUtil.showInfo("分类已新增");
                reloadList.run();
            }, this::showError);
        });

        updateButton.setOnAction(event -> {
            Category selected = listView.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showError("请先选择分类");
                return;
            }
            Integer sort = parseSortOrder(sortField.getText());
            if (nameField.getText() == null || nameField.getText().isBlank() || sort == null) {
                showError("分类名称不能为空，排序必须为整数");
                return;
            }
            CategorySaveRequest request = new CategorySaveRequest();
            request.id = selected.getId();
            request.name = nameField.getText().trim();
            request.sortOrder = sort;
            UiRequests.request(MessageTypes.MERCHANT_CATEGORY_SAVE, request, Category.class, saved -> {
                UiUtil.showInfo("分类已保存");
                reloadList.run();
            }, this::showError);
        });

        deleteButton.setOnAction(event -> {
            Category selected = listView.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showError("请先选择分类");
                return;
            }
            if (!UiUtil.confirm("确认删除分类“" + selected.getName() + "”？分类下还有商品时将无法删除。")) {
                return;
            }
            UiRequests.action(MessageTypes.MERCHANT_CATEGORY_DELETE, new IdRequest(selected.getId()), () -> {
                UiUtil.showInfo("分类已删除");
                reloadList.run();
            }, this::showError);
        });

        VBox content = new VBox(10,
                listView,
                new HBox(8, new Label("名称"), nameField, new Label("排序"), sortField),
                new HBox(8, addButton, updateButton, deleteButton));
        content.setPadding(new Insets(16));
        content.setPrefWidth(460);
        dialog.getDialogPane().setContent(content);
        reloadList.run();
        dialog.showAndWait();
    }

    private Integer parseSortOrder(String text) {
        try {
            return Integer.parseInt(text == null || text.isBlank() ? "0" : text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @FXML
    private void onLogout() {
        ClientApp.logout();
    }

    private void showError(String message) {
        UiUtil.showError(message);
    }
}
