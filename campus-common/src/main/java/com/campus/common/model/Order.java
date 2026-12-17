package com.campus.common.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * 订单（表 orders + order_items），所有订单相关消息都返回这个类型。
 *
 * @param riderId      未被抢单时为 null
 * @param pickupNodeId 店铺取餐点的地图节点
 * @param destNodeId   收货地点的地图节点
 * @param createdAt    格式 yyyy-MM-dd HH:mm:ss
 */
public record Order(long id, String orderNo,
                    long studentId, long shopId, String shopName, Long riderId,
                    int pickupNodeId, int destNodeId, String destNodeName,
                    BigDecimal totalAmount, OrderStatus status, String createdAt,
                    List<OrderItem> items) {
}
