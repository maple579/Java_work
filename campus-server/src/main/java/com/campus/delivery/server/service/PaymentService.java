package com.campus.delivery.server.service;

import com.campus.delivery.common.enums.OrderStatus;
import com.campus.delivery.common.enums.WalletBizType;
import com.campus.delivery.common.exception.BusinessException;
import com.campus.delivery.common.model.Order;
import com.campus.delivery.common.model.OrderItem;
import com.campus.delivery.common.model.Rider;
import com.campus.delivery.common.model.WalletTransaction;
import com.campus.delivery.common.protocol.ErrorCode;
import com.campus.delivery.server.dao.OrderDao;
import com.campus.delivery.server.dao.OrderDaoJdbc;
import com.campus.delivery.server.dao.OrderItemDao;
import com.campus.delivery.server.dao.OrderItemDaoJdbc;
import com.campus.delivery.server.dao.ProductDao;
import com.campus.delivery.server.dao.ProductDaoJdbc;
import com.campus.delivery.server.dao.RiderDao;
import com.campus.delivery.server.dao.RiderDaoJdbc;
import com.campus.delivery.server.dao.UserDao;
import com.campus.delivery.server.dao.UserDaoJdbc;
import com.campus.delivery.server.dao.WalletTransactionDao;
import com.campus.delivery.server.dao.WalletTransactionDaoJdbc;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * 支付、退款、确认收货与骑手入账（在调用方事务内执行）。
 * 约定：支付/退款/入账用订单+业务类型唯一约束防重复，所有余额与库存变动同事务提交。
 */
public class PaymentService {

    private final OrderDao orderDao = new OrderDaoJdbc();
    private final OrderItemDao orderItemDao = new OrderItemDaoJdbc();
    private final ProductDao productDao = new ProductDaoJdbc();
    private final UserDao userDao = new UserDaoJdbc();
    private final RiderDao riderDao = new RiderDaoJdbc();
    private final WalletTransactionDao walletDao = new WalletTransactionDaoJdbc();
    private final OrderQuerySupport orderQuerySupport = new OrderQuerySupport();

    public Order pay(Connection connection, long studentId, String orderNo) throws SQLException {
        Order order = orderQuerySupport.requireByOrderNo(connection, orderNo);
        requireStudent(order, studentId);

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            // 幂等：重复支付请求不再扣款
            if (walletDao.existsByOrderAndType(connection, order.getId(), WalletBizType.PAY)) {
                return order;
            }
            throw new BusinessException(ErrorCode.INVALID_STATE, "订单当前状态不可支付");
        }

        List<OrderItem> items = orderItemDao.findByOrderId(connection, order.getId());
        if (items.isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "订单没有商品明细");
        }
        for (OrderItem item : items) {
            if (item.getProductId() == null) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "订单中的商品已不可用: " + item.getProductName());
            }
            int updated = productDao.decreaseStock(connection, item.getProductId(), item.getQuantity());
            if (updated == 0) {
                throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK, "库存不足：" + item.getProductName());
            }
        }

        int debited = userDao.subtractBalance(connection, studentId, order.getTotalAmount());
        if (debited == 0) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_BALANCE);
        }
        BigDecimal balanceAfter = userDao.getBalance(connection, studentId);
        WalletTransaction transaction = new WalletTransaction();
        transaction.setUserId(studentId);
        transaction.setOrderId(order.getId());
        transaction.setBizType(WalletBizType.PAY);
        transaction.setAmount(order.getTotalAmount());
        transaction.setBalanceAfter(balanceAfter);
        walletDao.insert(connection, transaction);

        int updated = orderDao.markPaid(connection, order.getId(), studentId);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.INVALID_STATE, "订单状态已变化，请刷新后重试");
        }
        return orderQuerySupport.requireByOrderNo(connection, orderNo);
    }

    public Order cancelUnpaid(Connection connection, long studentId, String orderNo) throws SQLException {
        Order order = orderQuerySupport.requireByOrderNo(connection, orderNo);
        requireStudent(order, studentId);
        if (order.getStatus() == OrderStatus.CANCELLED) {
            return order;
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new BusinessException(ErrorCode.INVALID_STATE, "只有待支付订单可以取消");
        }
        int updated = orderDao.markCancelled(connection, order.getId(), studentId);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.INVALID_STATE, "订单状态已变化，请刷新后重试");
        }
        return orderQuerySupport.requireByOrderNo(connection, orderNo);
    }

    /**
     * 商家拒单时调用：恢复库存与余额、记录退款流水并置为已退款。
     * 重复调用保持幂等，不重复退款。
     */
    public Order refund(Connection connection, Order order) throws SQLException {
        if (order.getStatus() == OrderStatus.REFUNDED) {
            return orderQuerySupport.requireByOrderNo(connection, order.getOrderNo());
        }
        if (order.getStatus() != OrderStatus.PENDING_ACCEPT) {
            throw new BusinessException(ErrorCode.INVALID_STATE, "当前订单状态不能拒单退款");
        }
        if (walletDao.existsByOrderAndType(connection, order.getId(), WalletBizType.REFUND)) {
            int updated = orderDao.markRejected(connection, order.getId(), order.getMerchantId());
            if (updated == 0) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "订单状态已变化，无法退款");
            }
            return orderQuerySupport.requireByOrderNo(connection, order.getOrderNo());
        }

        List<OrderItem> items = orderItemDao.findByOrderId(connection, order.getId());
        for (OrderItem item : items) {
            if (item.getProductId() != null) {
                productDao.increaseStock(connection, item.getProductId(), item.getQuantity());
            }
        }
        int updated = orderDao.markRejected(connection, order.getId(), order.getMerchantId());
        if (updated == 0) {
            throw new BusinessException(ErrorCode.INVALID_STATE, "订单状态已变化，无法退款");
        }
        userDao.addBalance(connection, order.getStudentId(), order.getTotalAmount());
        BigDecimal balanceAfter = userDao.getBalance(connection, order.getStudentId());
        WalletTransaction transaction = new WalletTransaction();
        transaction.setUserId(order.getStudentId());
        transaction.setOrderId(order.getId());
        transaction.setBizType(WalletBizType.REFUND);
        transaction.setAmount(order.getTotalAmount());
        transaction.setBalanceAfter(balanceAfter);
        walletDao.insert(connection, transaction);
        return orderQuerySupport.requireByOrderNo(connection, order.getOrderNo());
    }

    /**
     * 学生确认收货：订单完成后给骑手记配送收入。
     */
    public Order confirmReceipt(Connection connection, long studentId, String orderNo) throws SQLException {
        Order order = orderQuerySupport.requireByOrderNo(connection, orderNo);
        requireStudent(order, studentId);
        if (order.getStatus() == OrderStatus.COMPLETED) {
            return order;
        }
        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new BusinessException(ErrorCode.INVALID_STATE, "订单尚未送达，不能确认收货");
        }

        if (order.getRiderId() != null && order.getDeliveryFee() != null && order.getDeliveryFee().signum() > 0) {
            Rider rider = riderDao.findById(connection, order.getRiderId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "骑手不存在"));
            if (!walletDao.existsByOrderAndType(connection, order.getId(), WalletBizType.RIDER_INCOME)) {
                long riderUserId = rider.getId();
                userDao.addBalance(connection, riderUserId, order.getDeliveryFee());
                BigDecimal riderBalanceAfter = userDao.getBalance(connection, riderUserId);
                WalletTransaction income = new WalletTransaction();
                income.setUserId(riderUserId);
                income.setOrderId(order.getId());
                income.setBizType(WalletBizType.RIDER_INCOME);
                income.setAmount(order.getDeliveryFee());
                income.setBalanceAfter(riderBalanceAfter);
                walletDao.insert(connection, income);
            }
        }

        int updated = orderDao.markCompleted(connection, order.getId(), studentId);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.INVALID_STATE, "订单状态已变化，请刷新后重试");
        }
        return orderQuerySupport.requireByOrderNo(connection, orderNo);
    }

    private void requireStudent(Order order, long studentId) {
        if (order.getStudentId() != studentId) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能操作自己的订单");
        }
    }
}
