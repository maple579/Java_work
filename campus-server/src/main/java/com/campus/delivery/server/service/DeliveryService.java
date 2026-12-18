package com.campus.delivery.server.service;

import com.campus.delivery.common.dto.RiderStats;
import com.campus.delivery.common.dto.RiderTask;
import com.campus.delivery.common.dto.RouteResult;
import com.campus.delivery.common.enums.OrderStatus;
import com.campus.delivery.common.enums.WalletBizType;
import com.campus.delivery.common.exception.BusinessException;
import com.campus.delivery.common.model.DeliveryRecord;
import com.campus.delivery.common.model.Merchant;
import com.campus.delivery.common.model.Order;
import com.campus.delivery.common.model.Rider;
import com.campus.delivery.common.protocol.ErrorCode;
import com.campus.delivery.server.dao.DeliveryRecordDao;
import com.campus.delivery.server.dao.DeliveryRecordDaoJdbc;
import com.campus.delivery.server.dao.MerchantDao;
import com.campus.delivery.server.dao.MerchantDaoJdbc;
import com.campus.delivery.server.dao.OrderDao;
import com.campus.delivery.server.dao.OrderDaoJdbc;
import com.campus.delivery.server.dao.RiderDao;
import com.campus.delivery.server.dao.RiderDaoJdbc;
import com.campus.delivery.server.dao.WalletTransactionDao;
import com.campus.delivery.server.dao.WalletTransactionDaoJdbc;
import com.campus.delivery.server.db.Db;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 骑手端：上下线、可抢订单、当前任务、抢单、取餐、送达、配送历史与收入（D07–D11）。
 */
public class DeliveryService {

    private final OrderDao orderDao = new OrderDaoJdbc();
    private final RiderDao riderDao = new RiderDaoJdbc();
    private final DeliveryRecordDao deliveryRecordDao = new DeliveryRecordDaoJdbc();
    private final MerchantDao merchantDao = new MerchantDaoJdbc();
    private final WalletTransactionDao walletDao = new WalletTransactionDaoJdbc();
    private final OrderQuerySupport orderQuerySupport = new OrderQuerySupport();
    private final MapService mapService = new MapService();

    public Rider updateOnline(long riderId, boolean online) {
        return Db.inTransaction(connection -> {
            int updated = riderDao.updateOnline(connection, riderId, online);
            if (updated == 0) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "骑手不存在");
            }
            return riderDao.findById(connection, riderId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "骑手不存在"));
        });
    }

    public List<Order> listAvailableOrders(long riderId) {
        return Db.read(connection -> {
            riderDao.findById(connection, riderId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "骑手不存在"));
            return orderQuerySupport.fillItems(connection, orderDao.listAvailable(connection));
        });
    }

    public RiderTask currentTask(long riderId) {
        TaskData data = Db.read(connection -> {
            riderDao.findById(connection, riderId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "骑手不存在"));
            List<Order> active = orderDao.listActiveByRider(connection, riderId);
            if (active.isEmpty()) {
                return null;
            }
            Order order = orderQuerySupport.fillItems(connection, active.get(0));
            Merchant merchant = merchantDao.findById(connection, order.getMerchantId()).orElse(null);
            long pickupNodeId = merchant == null ? -1L : merchant.getPickupNodeId();
            return new TaskData(order, pickupNodeId);
        });
        if (data == null) {
            return null;
        }
        RouteResult route = mapService.findRoute(data.pickupNodeId, data.order().getAddressNodeId());
        return new RiderTask(data.order(), route);
    }

    /**
     * 并发抢单核心：数据库条件更新受影响行数为 1 才算成功；
     * 配送记录与订单更新在同一事务；delivery_records.order_id 唯一约束兜底。
     */
    public Order claimOrder(long riderId, String orderNo) {
        requireOrderNo(orderNo);
        return Db.inTransaction(connection -> {
            Rider rider = riderDao.findById(connection, riderId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "骑手不存在"));
            if (!rider.isOnline()) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "请先上线再接单");
            }
            if (orderDao.countActiveByRider(connection, riderId) > 0) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "您有进行中的配送任务，请先完成");
            }
            Order order = orderQuerySupport.requireByOrderNo(connection, orderNo);
            if (order.getStatus() != OrderStatus.PENDING_DELIVERY) {
                if (order.getRiderId() != null) {
                    throw new BusinessException(ErrorCode.ALREADY_CLAIMED);
                }
                throw new BusinessException(ErrorCode.INVALID_STATE, "订单当前状态不可抢单");
            }
            int updated = orderDao.markClaimed(connection, order.getId(), riderId);
            if (updated == 0) {
                throw new BusinessException(ErrorCode.ALREADY_CLAIMED);
            }
            DeliveryRecord record = new DeliveryRecord();
            record.setOrderId(order.getId());
            record.setRiderId(riderId);
            record.setClaimedAt(LocalDateTime.now());
            record.setDeliveryFee(order.getDeliveryFee());
            deliveryRecordDao.insert(connection, record);
            return orderQuerySupport.requireByOrderNo(connection, orderNo);
        });
    }

    public Order pickupOrder(long riderId, String orderNo) {
        requireOrderNo(orderNo);
        return Db.inTransaction(connection -> {
            Order order = orderQuerySupport.requireByOrderNo(connection, orderNo);
            requireOwnership(order, riderId);
            if (order.getStatus() != OrderStatus.PENDING_PICKUP) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "订单当前状态不是待取餐");
            }
            int updated = orderDao.markPickedUp(connection, order.getId(), riderId);
            if (updated == 0) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "订单状态已变化，请刷新后重试");
            }
            int recordUpdated = deliveryRecordDao.markPickedUp(connection, order.getId(), riderId);
            if (recordUpdated == 0) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "配送记录状态异常");
            }
            return orderQuerySupport.requireByOrderNo(connection, orderNo);
        });
    }

    public Order deliverOrder(long riderId, String orderNo) {
        requireOrderNo(orderNo);
        return Db.inTransaction(connection -> {
            Order order = orderQuerySupport.requireByOrderNo(connection, orderNo);
            requireOwnership(order, riderId);
            if (order.getStatus() != OrderStatus.DELIVERING) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "订单当前状态不是配送中");
            }
            int updated = orderDao.markDelivered(connection, order.getId(), riderId);
            if (updated == 0) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "订单状态已变化，请刷新后重试");
            }
            int recordUpdated = deliveryRecordDao.markDelivered(connection, order.getId(), riderId);
            if (recordUpdated == 0) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "配送记录状态异常");
            }
            return orderQuerySupport.requireByOrderNo(connection, orderNo);
        });
    }

    public RiderStats history(long riderId) {
        return Db.read(connection -> {
            Rider rider = riderDao.findById(connection, riderId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "骑手不存在"));
            List<Order> history = orderQuerySupport.fillItems(connection, orderDao.listCompletedByRider(connection, riderId));
            BigDecimal totalIncome = history.stream()
                    .map(Order::getDeliveryFee)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal walletIncome = walletDao.sumByUserAndType(connection, rider.getId(), WalletBizType.RIDER_INCOME);
            RiderStats stats = new RiderStats();
            stats.completedOrderCount = history.size();
            stats.totalIncome = totalIncome;
            stats.walletIncome = walletIncome;
            stats.history = history;
            return stats;
        });
    }

    private void requireOwnership(Order order, long riderId) {
        if (order.getRiderId() == null || order.getRiderId() != riderId) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能操作自己的配送任务");
        }
    }

    private void requireOrderNo(String orderNo) {
        if (orderNo == null || orderNo.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "订单号不能为空");
        }
    }

    private record TaskData(Order order, long pickupNodeId) {
    }
}
