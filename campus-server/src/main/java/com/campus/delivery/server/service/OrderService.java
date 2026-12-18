package com.campus.delivery.server.service;

import com.campus.delivery.common.dto.OrderCreateRequest;
import com.campus.delivery.common.enums.OrderStatus;
import com.campus.delivery.common.exception.BusinessException;
import com.campus.delivery.common.model.Address;
import com.campus.delivery.common.model.Merchant;
import com.campus.delivery.common.model.Order;
import com.campus.delivery.common.model.OrderItem;
import com.campus.delivery.common.model.Product;
import com.campus.delivery.common.protocol.ErrorCode;
import com.campus.delivery.server.dao.AddressDao;
import com.campus.delivery.server.dao.AddressDaoJdbc;
import com.campus.delivery.server.dao.MerchantDao;
import com.campus.delivery.server.dao.MerchantDaoJdbc;
import com.campus.delivery.server.dao.OrderDao;
import com.campus.delivery.server.dao.OrderDaoJdbc;
import com.campus.delivery.server.dao.OrderItemDao;
import com.campus.delivery.server.dao.OrderItemDaoJdbc;
import com.campus.delivery.server.dao.ProductDao;
import com.campus.delivery.server.dao.ProductDaoJdbc;
import com.campus.delivery.server.db.Db;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 学生端订单服务（最小支撑，用于驱动 D 的完整业务流程）。
 */
public class OrderService {

    private static final BigDecimal DELIVERY_FEE = new BigDecimal("3.00");
    private static final DateTimeFormatter ORDER_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final ProductDao productDao = new ProductDaoJdbc();
    private final OrderDao orderDao = new OrderDaoJdbc();
    private final OrderItemDao orderItemDao = new OrderItemDaoJdbc();
    private final AddressDao addressDao = new AddressDaoJdbc();
    private final MerchantDao merchantDao = new MerchantDaoJdbc();
    private final PaymentService paymentService = new PaymentService();
    private final OrderQuerySupport orderQuerySupport = new OrderQuerySupport();

    public List<Product> listAvailableProducts() {
        return Db.read(productDao::listAvailable);
    }

    public List<Address> listAddresses(long studentId) {
        return Db.read(connection -> addressDao.listByUserId(connection, studentId));
    }

    public List<Order> listOrders(long studentId) {
        return Db.read(connection -> orderQuerySupport.fillItems(connection, orderDao.listByStudent(connection, studentId)));
    }

    public Order createOrder(long studentId, OrderCreateRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        if (request.quantity <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "购买数量必须大于 0");
        }
        return Db.inTransaction(connection -> {
            Product product = productDao.findById(connection, request.productId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "商品不存在"));
            if (!product.isOnSale()) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "商品已下架");
            }
            Merchant merchant = merchantDao.findById(connection, product.getMerchantId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "商家不存在"));
            if (!merchant.isOpen()) {
                throw new BusinessException(ErrorCode.INVALID_STATE, "店铺休息中，暂不接单");
            }
            if (product.getStock() < request.quantity) {
                throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK, "库存不足：" + product.getName());
            }
            Address address = addressDao.findByIdAndUserId(connection, request.addressId, studentId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "收货地址不存在"));
            BigDecimal unitPrice = product.getPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal goodsAmount = unitPrice.multiply(BigDecimal.valueOf(request.quantity))
                    .setScale(2, RoundingMode.HALF_UP);

            Order order = new Order();
            order.setOrderNo(generateOrderNo());
            order.setStudentId(studentId);
            order.setMerchantId(product.getMerchantId());
            order.setRiderId(null);
            order.setAddressContact(address.getContactName());
            order.setAddressPhone(address.getPhone());
            order.setAddressDetail(address.getDetail());
            order.setAddressNodeId(address.getNodeId());
            order.setGoodsAmount(goodsAmount);
            order.setDeliveryFee(DELIVERY_FEE);
            order.setTotalAmount(goodsAmount.add(DELIVERY_FEE));
            order.setStatus(OrderStatus.PENDING_PAYMENT);
            long orderId = orderDao.insert(connection, order);

            OrderItem item = new OrderItem();
            item.setOrderId(orderId);
            item.setProductId(product.getId());
            item.setProductName(product.getName());
            item.setUnitPrice(unitPrice);
            item.setQuantity(request.quantity);
            item.setSubtotal(goodsAmount);
            orderItemDao.insert(connection, item);

            return orderQuerySupport.requireById(connection, orderId);
        });
    }

    public Order payOrder(long studentId, String orderNo) {
        requireOrderNo(orderNo);
        return Db.inTransaction(connection -> paymentService.pay(connection, studentId, orderNo));
    }

    public Order cancelOrder(long studentId, String orderNo) {
        requireOrderNo(orderNo);
        return Db.inTransaction(connection -> paymentService.cancelUnpaid(connection, studentId, orderNo));
    }

    public Order confirmReceipt(long studentId, String orderNo) {
        requireOrderNo(orderNo);
        return Db.inTransaction(connection -> paymentService.confirmReceipt(connection, studentId, orderNo));
    }

    private String generateOrderNo() {
        return "CD" + LocalDateTime.now().format(ORDER_TIME)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }

    private void requireOrderNo(String orderNo) {
        if (orderNo == null || orderNo.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "订单号不能为空");
        }
    }
}
