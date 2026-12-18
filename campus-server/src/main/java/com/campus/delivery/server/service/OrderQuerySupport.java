package com.campus.delivery.server.service;

import com.campus.delivery.common.exception.BusinessException;
import com.campus.delivery.common.model.Order;
import com.campus.delivery.common.protocol.ErrorCode;
import com.campus.delivery.server.dao.OrderDao;
import com.campus.delivery.server.dao.OrderDaoJdbc;
import com.campus.delivery.server.dao.OrderItemDao;
import com.campus.delivery.server.dao.OrderItemDaoJdbc;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * 订单查询辅助：统一补齐明细。
 */
public class OrderQuerySupport {

    private final OrderDao orderDao = new OrderDaoJdbc();
    private final OrderItemDao orderItemDao = new OrderItemDaoJdbc();

    public Order requireByOrderNo(Connection connection, String orderNo) throws SQLException {
        Order order = orderDao.findByOrderNo(connection, orderNo)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "订单不存在: " + orderNo));
        return fillItems(connection, order);
    }

    public Order requireById(Connection connection, long orderId) throws SQLException {
        Order order = orderDao.findById(connection, orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "订单不存在: " + orderId));
        return fillItems(connection, order);
    }

    public Order fillItems(Connection connection, Order order) throws SQLException {
        order.setItems(orderItemDao.findByOrderId(connection, order.getId()));
        return order;
    }

    public List<Order> fillItems(Connection connection, List<Order> orders) throws SQLException {
        for (Order order : orders) {
            order.setItems(orderItemDao.findByOrderId(connection, order.getId()));
        }
        return orders;
    }
}
