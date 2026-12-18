package com.campus.client.ui.admin;

import com.campus.client.net.MockTransport;
import com.campus.common.dto.Empty;
import com.campus.common.model.Order;
import com.campus.common.model.OrderItem;
import com.campus.common.model.OrderStatus;
import com.campus.common.protocol.MessageType;

import java.math.BigDecimal;
import java.util.List;

/** 管理员端假数据（负责人 B）：ADMIN_ORDERS。店铺、商品、地点与 sql/data.sql 一致。 */
public final class AdminMock {
    static final List<Order> ORDERS = List.of(
            order(4, "20261217193512004", null, 9, "宿舍2栋", OrderStatus.WAITING_ACCEPT, "2026-12-17 19:35:12",
                    item(3, "红烧牛肉面", "18.00", 1)),
            order(3, "20261217183020003", 3L, 8, "宿舍1栋", OrderStatus.DELIVERING, "2026-12-17 18:30:20",
                    item(2, "番茄炒蛋饭", "12.00", 1), item(5, "冰镇酸梅汤", "4.00", 1)),
            order(2, "20261217121005002", null, 10, "宿舍3栋", OrderStatus.REFUNDED, "2026-12-17 12:10:05",
                    item(4, "酸辣土豆丝", "8.00", 2)),
            order(1, "20261217114501001", 4L, 9, "宿舍2栋", OrderStatus.COMPLETED, "2026-12-17 11:45:01",
                    item(1, "宫保鸡丁饭", "15.00", 2), item(4, "酸辣土豆丝", "8.00", 1)));

    private AdminMock() {
    }

    public static void install(MockTransport mock) {
        mock.on(MessageType.ADMIN_ORDERS, (Empty req) -> ORDERS);
    }

    private static OrderItem item(long productId, String name, String price, int qty) {
        return new OrderItem(productId, name, new BigDecimal(price), qty);
    }

    private static Order order(long id, String no, Long riderId, int destNode, String destName,
                               OrderStatus status, String createdAt, OrderItem... items) {
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItem i : items) {
            total = total.add(i.subtotal());
        }
        return new Order(id, no, 1, 1, "第一食堂·家常小炒", riderId, 2, destNode, destName,
                total, status, createdAt, List.of(items));
    }
}
