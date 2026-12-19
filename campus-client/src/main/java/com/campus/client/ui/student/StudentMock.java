package com.campus.client.ui.student;

import com.campus.client.AppContext;
import com.campus.client.net.MockTransport;
import com.campus.client.ui.map.MapMock;
import com.campus.common.dto.CartLine;
import com.campus.common.dto.Empty;
import com.campus.common.dto.IdReq;
import com.campus.common.dto.PlaceOrderReq;
import com.campus.common.dto.RechargeReq;
import com.campus.common.dto.UserInfo;
import com.campus.common.model.MapNode;
import com.campus.common.model.Order;
import com.campus.common.model.OrderItem;
import com.campus.common.model.OrderStatus;
import com.campus.common.model.Product;
import com.campus.common.model.Shop;
import com.campus.common.path.PathFinders;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 离线演示用。重新启动客户端后，商品库存、余额和订单恢复初始状态。 */
public final class StudentMock {
    private final MockTransport mock;
    private final Shop shop = new Shop(1, 2, "第一食堂·家常小炒", 2);
    private final Map<Long, Product> products = new LinkedHashMap<>();
    private final LinkedHashMap<Long, Order> orders = new LinkedHashMap<>();
    private static BigDecimal balance;

    private StudentMock(MockTransport mock) {
        this.mock = mock;
        addProduct(1, "宫保鸡丁饭", "15.00", 20);
        addProduct(2, "番茄炒蛋饭", "12.00", 20);
        addProduct(3, "红烧牛肉面", "18.00", 10);
        addProduct(4, "酸辣土豆丝", "8.00", 30);
        addProduct(5, "冰镇酸梅汤", "4.00", 1);
    }

    private void addProduct(long id, String name, String price, int stock) {
        products.put(id, new Product(id, shop.id(), name, new BigDecimal(price), stock, true));
    }

    public static void install(MockTransport mock) {
        StudentMock data = new StudentMock(mock);
        balance = new BigDecimal("100.00");
        mock.on(MessageType.LIST_SHOPS, data::listShops);
        mock.on(MessageType.LIST_PRODUCTS, data::listProducts);
        mock.on(MessageType.PLACE_ORDER, data::placeOrder);
        mock.on(MessageType.RECHARGE, data::recharge);
        mock.on(MessageType.MY_ORDERS, data::myOrders);
        mock.on(MessageType.CONFIRM_RECEIPT, data::confirmReceipt);
    }

    // 只供离线演示使用，避免覆盖登录模块给所有角色注册的 MY_PROFILE。
    static BigDecimal balance() {
        return balance;
    }

    private UserInfo recharge(RechargeReq request) {
        if (!request.valid() || balance.add(request.amount()).compareTo(RechargeReq.MAX_BALANCE) > 0) {
            throw new MockTransport.Fail(ResultCode.BAD_REQUEST, "充值金额无效或余额超出上限");
        }
        balance = balance.add(request.amount());
        UserInfo user = AppContext.currentUser();
        return new UserInfo(user.id(), user.username(), user.displayName(), user.role(), balance);
    }

    private List<Shop> listShops(Empty request) {
        return List.of(shop);
    }

    private List<Product> listProducts(IdReq request) {
        if (request.id() != shop.id()) {
            return List.of();
        }
        return new ArrayList<>(products.values());
    }

    private List<Order> myOrders(Empty request) {
        return new ArrayList<>(orders.reversed().values());
    }

    private String destination(int id) {
        if (!PathFinders.create(MapMock.MAP).shortestPath(shop.pickupNodeId(), id).reachable()) {
            throw new MockTransport.Fail(ResultCode.BAD_REQUEST, "无法配送到该地点，请更换收货地点");
        }
        for (MapNode node : MapMock.MAP.nodes()) {
            if (node.id() == id) {
                return node.name();
            }
        }
        throw new MockTransport.Fail(ResultCode.BAD_REQUEST, "请选择收货地点");
    }

    private Order placeOrder(PlaceOrderReq request) {
        if (request.lines().isEmpty()) {
            throw new MockTransport.Fail(ResultCode.BAD_REQUEST, "购物车为空");
        }
        String destName = destination(request.destNodeId());
        List<OrderItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        // 在副本上扣库存，等所有商品和余额都检查完再更新原数据。
        Map<Long, Product> remaining = new LinkedHashMap<>(products);
        for (CartLine line : request.lines()) {
            Product p = remaining.get(line.productId());
            if (p == null || p.shopId() != request.shopId() || line.quantity() <= 0) {
                throw new MockTransport.Fail(ResultCode.BAD_REQUEST, "请检查商品和数量");
            }
            if (line.quantity() > p.stock()) {
                throw new MockTransport.Fail(ResultCode.OUT_OF_STOCK, p.name() + "库存不足");
            }
            OrderItem item = new OrderItem(p.id(), p.name(), p.price(), line.quantity());
            items.add(item);
            total = total.add(item.subtotal());
            remaining.put(p.id(), new Product(p.id(), p.shopId(), p.name(), p.price(),
                    p.stock() - line.quantity(), true));
        }
        if (total.compareTo(balance) > 0) {
            throw new MockTransport.Fail(ResultCode.INSUFFICIENT_BALANCE, "余额不足");
        }
        balance = balance.subtract(total);
        products.putAll(remaining);
        long id = orders.size() + 1;
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        Order order = new Order(id, "MOCK-" + id, 1, shop.id(), shop.name(), null, shop.pickupNodeId(),
                request.destNodeId(), destName, total, OrderStatus.WAITING_ACCEPT, time, items);
        orders.put(id, order);
        simulateDelivery(id);
        return order;
    }

    private Order confirmReceipt(IdReq request) {
        Order order = orders.get(request.id());
        if (order == null || order.status() != OrderStatus.DELIVERED) {
            throw new MockTransport.Fail(ResultCode.INVALID_STATE, "只有已送达的订单可以确认收货");
        }
        return changeStatus(order, OrderStatus.COMPLETED);
    }

    private Order changeStatus(Order order, OrderStatus status) {
        Long rider = order.riderId();
        if (status == OrderStatus.DELIVERING) {
            rider = 3L;
        }
        Order updated = new Order(order.id(), order.orderNo(), order.studentId(), order.shopId(),
                order.shopName(), rider, order.pickupNodeId(), order.destNodeId(), order.destNodeName(),
                order.totalAmount(), status, order.createdAt(), order.items());
        orders.put(order.id(), updated);
        UserInfo user = AppContext.currentUser();
        if (user != null && user.id() == order.studentId()) {
            mock.push(MessageType.ORDER_UPDATED, updated);
        }
        return updated;
    }

    // 各订单分别计时。每 3 秒模拟一次商家或骑手操作，送达后等学生自己确认。
    private void simulateDelivery(long id) {
        var timer = new Timeline();
        int seconds = 0;
        for (var status : List.of(OrderStatus.COOKING, OrderStatus.WAITING_DELIVERY,
                OrderStatus.DELIVERING, OrderStatus.DELIVERED)) {
            seconds += 3;
            timer.getKeyFrames().add(new KeyFrame(Duration.seconds(seconds),
                    event -> changeStatus(orders.get(id), status)));
        }
        timer.play();
    }
}
