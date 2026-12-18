package com.campus.delivery.client.controller;

import com.campus.delivery.client.ClientApp;
import com.campus.delivery.client.component.CampusMapView;
import com.campus.delivery.client.session.SessionContext;
import com.campus.delivery.client.util.UiRequests;
import com.campus.delivery.client.util.UiUtil;
import com.campus.delivery.common.dto.MapData;
import com.campus.delivery.common.dto.OrderActionRequest;
import com.campus.delivery.common.dto.RiderStats;
import com.campus.delivery.common.dto.RiderStatusRequest;
import com.campus.delivery.common.dto.RiderTask;
import com.campus.delivery.common.dto.UserProfile;
import com.campus.delivery.common.enums.OrderStatus;
import com.campus.delivery.common.model.Order;
import com.campus.delivery.common.protocol.MessageTypes;
import com.google.gson.reflect.TypeToken;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.StackPane;

import java.lang.reflect.Type;
import java.util.List;

/**
 * 骑手端控制器：D07 上下线与可抢订单、D08 并发抢单、D09 取餐/送达与归属校验、D10 地图与路径、D11 历史与收入。
 */
public class RiderController {

    private static final Type ORDER_LIST = new TypeToken<List<Order>>() { }.getType();

    @FXML
    private Label riderNameLabel;
    @FXML
    private ToggleButton onlineToggle;
    @FXML
    private Button claimButton;

    @FXML
    private TableView<Order> availableTable;
    @FXML
    private TableColumn<Order, String> availOrderNoColumn;
    @FXML
    private TableColumn<Order, String> availShopColumn;
    @FXML
    private TableColumn<Order, String> availItemsColumn;
    @FXML
    private TableColumn<Order, String> availAddressColumn;
    @FXML
    private TableColumn<Order, String> availDeliveryFeeColumn;

    @FXML
    private Label currentInfoLabel;
    @FXML
    private Button pickupButton;
    @FXML
    private Button deliverButton;
    @FXML
    private Label distanceLabel;
    @FXML
    private StackPane mapContainer;

    @FXML
    private Label historyCountLabel;
    @FXML
    private Label incomeLabel;
    @FXML
    private Label walletIncomeLabel;
    @FXML
    private TableView<Order> historyTable;
    @FXML
    private TableColumn<Order, String> historyOrderNoColumn;
    @FXML
    private TableColumn<Order, String> historyShopColumn;
    @FXML
    private TableColumn<Order, String> historyCompletedColumn;
    @FXML
    private TableColumn<Order, String> historyDeliveryFeeColumn;

    private final CampusMapView mapView = new CampusMapView();
    private boolean online;
    private Order currentOrder;

    @FXML
    private void initialize() {
        initAvailableTable();
        initHistoryTable();

        mapContainer.getChildren().add(mapView);
        mapView.prefWidthProperty().bind(mapContainer.widthProperty());
        mapView.prefHeightProperty().bind(mapContainer.heightProperty());

        UserProfile profile = SessionContext.get();
        if (profile != null) {
            riderNameLabel.setText(profile.username);
            online = Boolean.TRUE.equals(profile.online);
        }
        onlineToggle.setSelected(online);
        updateOnlineUi();

        ClientApp.connection().setPushHandler(push -> {
            if (MessageTypes.PUSH_ORDER_EVENT.equals(push.getType())) {
                Platform.runLater(() -> {
                    loadAvailable();
                    loadCurrent();
                    loadHistory();
                });
            }
        });

        loadMap();
        loadAvailable();
        loadCurrent();
        loadHistory();
    }

    private void initAvailableTable() {
        availableTable.setItems(FXCollections.observableArrayList());
        availableTable.setPlaceholder(new Label("暂无可抢订单"));
        availOrderNoColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getOrderNo()));
        availShopColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getMerchantName()));
        availItemsColumn.setCellValueFactory(cell -> new SimpleStringProperty(UiUtil.itemsText(cell.getValue())));
        availAddressColumn.setCellValueFactory(cell -> {
            Order order = cell.getValue();
            return new SimpleStringProperty(order.getAddressDetail() + "（" + order.getAddressContact() + "）");
        });
        availDeliveryFeeColumn.setCellValueFactory(cell -> new SimpleStringProperty(UiUtil.money(cell.getValue().getDeliveryFee())));
    }

    private void initHistoryTable() {
        historyTable.setItems(FXCollections.observableArrayList());
        historyTable.setPlaceholder(new Label("暂无已完成配送"));
        historyOrderNoColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getOrderNo()));
        historyShopColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getMerchantName()));
        historyCompletedColumn.setCellValueFactory(cell -> new SimpleStringProperty(UiUtil.dateTime(cell.getValue().getCompletedAt())));
        historyDeliveryFeeColumn.setCellValueFactory(cell -> new SimpleStringProperty(UiUtil.money(cell.getValue().getDeliveryFee())));
    }

    private void loadMap() {
        UiRequests.request(MessageTypes.MAP_LOAD, null, MapData.class, data -> {
            if (data != null) {
                mapView.setMapData(data);
            }
        }, this::showError);
    }

    private void loadAvailable() {
        if (!online) {
            availableTable.getItems().clear();
            return;
        }
        UiRequests.<List<Order>>request(MessageTypes.RIDER_AVAILABLE_ORDERS, null, ORDER_LIST,
                list -> availableTable.getItems().setAll(list == null ? List.of() : list), this::showError);
    }

    private void loadCurrent() {
        UiRequests.request(MessageTypes.RIDER_CURRENT_TASK, null, RiderTask.class, task -> {
            if (task == null || task.order == null) {
                currentOrder = null;
                currentInfoLabel.setText("暂无进行中的配送任务。上线后可在“可抢订单”抢单，抢单成功后这里会显示配送信息与最短路径。");
                distanceLabel.setText("");
                pickupButton.setDisable(true);
                deliverButton.setDisable(true);
                mapView.setRoute(null);
                return;
            }
            currentOrder = task.order;
            StringBuilder info = new StringBuilder();
            info.append("订单号：").append(task.order.getOrderNo())
                    .append("    状态：").append(task.order.getStatus().getLabel())
                    .append("\n店铺：").append(task.order.getMerchantName())
                    .append("    商品：").append(UiUtil.itemsText(task.order))
                    .append("\n送达：").append(task.order.getAddressDetail())
                    .append("（").append(task.order.getAddressContact()).append(" ").append(task.order.getAddressPhone()).append("）")
                    .append("    配送费：￥").append(UiUtil.money(task.order.getDeliveryFee()));
            if (task.order.getStatus() == OrderStatus.DELIVERED) {
                info.append("\n已送达，等待学生确认收货；确认后配送费记入收入。");
            }
            currentInfoLabel.setText(info.toString());

            pickupButton.setDisable(task.order.getStatus() != OrderStatus.PENDING_PICKUP);
            deliverButton.setDisable(task.order.getStatus() != OrderStatus.DELIVERING);

            if (task.route == null) {
                distanceLabel.setText("路径：-");
                mapView.setRoute(null);
            } else if (task.route.reachable) {
                distanceLabel.setText("最短路径：" + String.format("%.0f", task.route.distanceMeters) + " 米");
                mapView.setRoute(task.route);
            } else {
                distanceLabel.setText("无法到达目的地");
                mapView.setRoute(task.route);
            }
        }, this::showError);
    }

    private void loadHistory() {
        UiRequests.request(MessageTypes.RIDER_HISTORY, null, RiderStats.class, stats -> {
            if (stats == null) {
                return;
            }
            historyCountLabel.setText("已完成配送：" + stats.completedOrderCount + " 单");
            incomeLabel.setText("配送费合计：￥" + UiUtil.money(stats.totalIncome));
            walletIncomeLabel.setText("钱包入账合计：￥" + UiUtil.money(stats.walletIncome));
            historyTable.getItems().setAll(stats.history == null ? List.of() : stats.history);
        }, this::showError);
    }

    @FXML
    private void onToggleOnline() {
        boolean target = onlineToggle.isSelected();
        RiderStatusRequest request = new RiderStatusRequest(target);
        UiRequests.request(MessageTypes.RIDER_STATUS_UPDATE, request, UserProfile.class, profile -> {
            online = target;
            if (profile != null) {
                SessionContext.set(profile);
            }
            updateOnlineUi();
            loadAvailable();
            loadCurrent();
            loadHistory();
        }, error -> {
            onlineToggle.setSelected(online);
            showError(error);
        });
    }

    @FXML
    private void onClaim() {
        Order order = availableTable.getSelectionModel().getSelectedItem();
        if (order == null) {
            showError("请先选择可抢订单");
            return;
        }
        if (!online) {
            showError("请先上线再接单");
            return;
        }
        UiRequests.request(MessageTypes.RIDER_ORDER_CLAIM, new OrderActionRequest(order.getOrderNo()), Order.class,
                claimed -> {
                    UiUtil.showInfo("抢单成功：" + claimed.getOrderNo() + "\n请在“当前配送”中取餐并送达");
                    loadAvailable();
                    loadCurrent();
                    loadHistory();
                }, this::showError);
    }

    @FXML
    private void onPickup() {
        if (currentOrder == null) {
            showError("当前没有配送任务");
            return;
        }
        UiRequests.request(MessageTypes.RIDER_ORDER_PICKUP, new OrderActionRequest(currentOrder.getOrderNo()), Order.class,
                updated -> {
                    UiUtil.showInfo("已确认取餐，开始配送：" + updated.getOrderNo());
                    loadCurrent();
                    loadHistory();
                    loadAvailable();
                }, this::showError);
    }

    @FXML
    private void onDeliver() {
        if (currentOrder == null) {
            showError("当前没有配送任务");
            return;
        }
        UiRequests.request(MessageTypes.RIDER_ORDER_DELIVER, new OrderActionRequest(currentOrder.getOrderNo()), Order.class,
                updated -> {
                    UiUtil.showInfo("已确认送达，等待学生确认收货：" + updated.getOrderNo());
                    loadCurrent();
                    loadHistory();
                    loadAvailable();
                }, this::showError);
    }

    @FXML
    private void onRefreshAvailable() {
        loadAvailable();
    }

    @FXML
    private void onRefreshCurrent() {
        loadCurrent();
    }

    @FXML
    private void onRefreshHistory() {
        loadHistory();
    }

    @FXML
    private void onLogout() {
        ClientApp.logout();
    }

    private void updateOnlineUi() {
        onlineToggle.setSelected(online);
        onlineToggle.setText(online ? "在线接单中" : "已下线");
        claimButton.setDisable(!online);
    }

    private void showError(String message) {
        UiUtil.showError(message);
    }
}
