package com.campus.client.ui.merchant;

import com.campus.client.net.MockTransport;
import com.campus.common.dto.IdReq;
import com.campus.common.dto.SaveProductReq;
import com.campus.common.model.Order;
import com.campus.common.model.OrderItem;
import com.campus.common.model.OrderStatus;
import com.campus.common.model.Product;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 商家端假数据（负责人 D）：MY_SHOP_PRODUCTS、SAVE_PRODUCT、SHOP_ORDERS、ACCEPT_ORDER、REJECT_ORDER、FINISH_COOKING。 */
public final class MerchantMock {
    private static final Map<Long, Product> PRODUCTS = new LinkedHashMap<>();
    private static final Map<Long, Order> ORDERS = new LinkedHashMap<>();

    private MerchantMock() {
    }

    public static void install(MockTransport mock) {
        PRODUCTS.clear();
        ORDERS.clear();
        PRODUCTS.put(1L, new Product(1, 1, "宫保鸡丁饭", new BigDecimal("15.00"), 20, true));
        PRODUCTS.put(2L, new Product(2, 1, "红烧牛肉面", new BigDecimal("18.00"), 10, false));
        sample(101, OrderStatus.WAITING_ACCEPT, null);
        sample(102, OrderStatus.WAITING_DELIVERY, null);
        sample(103, OrderStatus.DELIVERING, 3L);
        mock.on(MessageType.MY_SHOP_PRODUCTS, req -> new ArrayList<>(PRODUCTS.values()));
        mock.on(MessageType.SAVE_PRODUCT, MerchantMock::save);
        mock.on(MessageType.SHOP_ORDERS, req -> orders());
        mock.on(MessageType.ACCEPT_ORDER, (IdReq req) ->
                change(mock, req.id(), OrderStatus.WAITING_ACCEPT, OrderStatus.COOKING, null));
        mock.on(MessageType.REJECT_ORDER, (IdReq req) ->
                change(mock, req.id(), OrderStatus.WAITING_ACCEPT, OrderStatus.REFUNDED, null));
        mock.on(MessageType.FINISH_COOKING, (IdReq req) ->
                change(mock, req.id(), OrderStatus.COOKING, OrderStatus.WAITING_DELIVERY, null));
    }

    private static void sample(long id, OrderStatus status, Long rider) {
        ORDERS.put(id, new Order(id, "DEMO-" + id, 1, 1, "荔园食堂", rider, 2, 8,
                "榕园宿舍区", new BigDecimal("15.00"), status, "2026-12-18 12:00:00",
                List.of(new OrderItem(1, "宫保鸡丁饭", new BigDecimal("15.00"), 1))));
    }

    private static Product save(SaveProductReq req) {
        if (req.name() == null || req.name().isBlank() || req.price() == null
                || req.price().signum() < 0 || req.price().stripTrailingZeros().scale() > 2 || req.stock() < 0) {
            throw new MockTransport.Fail(ResultCode.BAD_REQUEST, "请检查商品信息");
        }
        if (req.id() != null && !PRODUCTS.containsKey(req.id())) {
            throw new MockTransport.Fail(ResultCode.FORBIDDEN, "商品不属于本店");
        }
        long id = req.id() == null ? PRODUCTS.size() + 1L : req.id();
        Product product = new Product(id, 1, req.name(), req.price(), req.stock(), req.onSale());
        PRODUCTS.put(id, product);
        return product;
    }

    /** D 的两个角色共享一组离线订单，切换账号仍可以操作同一笔订单。 */
    public static List<Order> orders() {
        return new ArrayList<>(ORDERS.values());
    }

    public static Order change(MockTransport mock, long id, OrderStatus from, OrderStatus to, Long rider) {
        Order old = ORDERS.get(id);
        if (old == null) throw new MockTransport.Fail(ResultCode.NOT_FOUND, "订单不存在");
        if (to == OrderStatus.DELIVERED && !Objects.equals(rider, old.riderId())) {
            throw new MockTransport.Fail(ResultCode.FORBIDDEN, "只能送达自己的订单");
        }
        if (old.status() != from) throw new MockTransport.Fail(to == OrderStatus.DELIVERING ?
                ResultCode.ALREADY_CLAIMED : ResultCode.INVALID_STATE, "订单状态已变化");
        Order next = new Order(old.id(), old.orderNo(), old.studentId(), old.shopId(), old.shopName(),
                to == OrderStatus.DELIVERING ? rider : old.riderId(), old.pickupNodeId(), old.destNodeId(),
                old.destNodeName(), old.totalAmount(), to, old.createdAt(), old.items());
        ORDERS.put(id, next);
        mock.push(MessageType.ORDER_UPDATED, next);
        return next;
    }
}
