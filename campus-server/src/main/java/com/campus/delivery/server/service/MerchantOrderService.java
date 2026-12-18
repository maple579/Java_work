package com.campus.delivery.server.service;

import com.campus.delivery.common.dto.MerchantStats;
import com.campus.delivery.common.enums.OrderStatus;
import com.campus.delivery.common.exception.BusinessException;
import com.campus.delivery.common.model.Order;
import com.campus.delivery.common.protocol.ErrorCode;
import com.campus.delivery.server.dao.OrderDao;
import com.campus.delivery.server.dao.OrderDaoJdbc;
import com.campus.delivery.server.db.Db;

import java.util.List;

/**
 * 商家订单处理与经营统计（D05–D06）。
 */
public class MerchantOrderService {

    private final OrderDao orderDao = new OrderDaoJdbc();
    private final OrderQuerySupport orderQuerySupport = new OrderQuerySupport();
    private final PaymentService paymentService = new PaymentService();

    public List<Order> listOrders(long merchantId) {
        return Db.read(connection -> orderQuerySupport.fillItems(connection, orderDao.listByMerchant(connection, merchantId)));
    }

    public Order accept(long merchantId, String orderNo) {
        requireOrderNo(orderNo);
        return Db.inTransaction(connection -> {
            Order order = orderQuerySupport.requireByOrderNo(connection, orderNo);
            requireMerchant(order, merchantId);
            if (order.getStatus() == OrderStatus.PREPARING) {
                return order;
            }
            if (order.getStatus() != OrderStatus.PENDING_ACCEPT) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "订单当前状态不能接单");
            }
            int updated = orderDao.markAccepted(connection, order.getId(), merchantId);
            if (updated == 0) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "订单状态已变化，请刷新后重试");
            }
            return orderQuerySupport.requireByOrderNo(connection, orderNo);
        });
    }

    public Order reject(long merchantId, String orderNo) {
        requireOrderNo(orderNo);
        return Db.inTransaction(connection -> {
            Order order = orderQuerySupport.requireByOrderNo(connection, orderNo);
            requireMerchant(order, merchantId);
            return paymentService.refund(connection, order);
        });
    }

    public Order prepare(long merchantId, String orderNo) {
        requireOrderNo(orderNo);
        return Db.inTransaction(connection -> {
            Order order = orderQuerySupport.requireByOrderNo(connection, orderNo);
            requireMerchant(order, merchantId);
            if (order.getStatus() == OrderStatus.PENDING_DELIVERY) {
                return order;
            }
            if (order.getStatus() != OrderStatus.PREPARING) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "订单当前状态不能出餐");
            }
            int updated = orderDao.markPrepared(connection, order.getId(), merchantId);
            if (updated == 0) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "订单状态已变化，请刷新后重试");
            }
            return orderQuerySupport.requireByOrderNo(connection, orderNo);
        });
    }

    public MerchantStats stats(long merchantId) {
        return Db.read(connection -> orderDao.merchantStats(connection, merchantId));
    }

    private void requireOrderNo(String orderNo) {
        if (orderNo == null || orderNo.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "订单号不能为空");
        }
    }

    private void requireMerchant(Order order, long merchantId) {
        if (order.getMerchantId() != merchantId) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能操作本店订单");
        }
    }
}
