package com.campus.delivery.server.net;

import com.campus.delivery.common.dto.CategorySaveRequest;
import com.campus.delivery.common.dto.IdRequest;
import com.campus.delivery.common.dto.LoginRequest;
import com.campus.delivery.common.dto.OrderActionRequest;
import com.campus.delivery.common.dto.OrderCreateRequest;
import com.campus.delivery.common.dto.ProductIdRequest;
import com.campus.delivery.common.dto.ProductSaveRequest;
import com.campus.delivery.common.dto.ProductStatusRequest;
import com.campus.delivery.common.dto.RiderStatusRequest;
import com.campus.delivery.common.dto.ShopUpdateRequest;
import com.campus.delivery.common.dto.StockUpdateRequest;
import com.campus.delivery.common.dto.UserProfile;
import com.campus.delivery.common.enums.Role;
import com.campus.delivery.common.exception.BusinessException;
import com.campus.delivery.common.model.Order;
import com.campus.delivery.common.protocol.ErrorCode;
import com.campus.delivery.common.protocol.MessageTypes;
import com.campus.delivery.common.protocol.Request;
import com.campus.delivery.common.protocol.Response;
import com.campus.delivery.common.util.JsonUtil;
import com.campus.delivery.server.service.AuthService;
import com.campus.delivery.server.service.DeliveryService;
import com.campus.delivery.server.service.MapService;
import com.campus.delivery.server.service.MerchantOrderService;
import com.campus.delivery.server.service.MerchantService;
import com.campus.delivery.server.service.OrderService;
import com.campus.delivery.server.service.ProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 请求路由。集中做角色校验与消息分发；业务错误转成统一失败响应。
 */
public class MessageRouter {

    private static final Logger LOG = LoggerFactory.getLogger(MessageRouter.class);

    private final AuthService authService = new AuthService();
    private final OrderService orderService = new OrderService();
    private final ProductService productService = new ProductService();
    private final MerchantService merchantService = new MerchantService();
    private final MerchantOrderService merchantOrderService = new MerchantOrderService();
    private final DeliveryService deliveryService = new DeliveryService();
    private final MapService mapService = new MapService();
    private final PushService pushService;

    public MessageRouter(PushService pushService) {
        this.pushService = pushService;
    }

    public Response handle(ClientSession session, Request request) {
        String requestId = request == null ? null : request.getRequestId();
        String type = request == null ? null : request.getType();
        try {
            if (type == null || type.isBlank()) {
                throw new BusinessException(ErrorCode.INVALID_REQUEST, "缺少消息类型");
            }
            return switch (type) {
                case MessageTypes.PING -> Response.ok(requestId, "PONG");
                case MessageTypes.AUTH_LOGIN -> login(session, request, requestId);
                case MessageTypes.AUTH_LOGOUT -> logout(session, requestId);
                case MessageTypes.AUTH_ME -> me(session, requestId);

                case MessageTypes.STUDENT_PRODUCT_LIST -> studentProductList(session, requestId);
                case MessageTypes.STUDENT_ADDRESS_LIST -> studentAddressList(session, requestId);
                case MessageTypes.STUDENT_ORDER_CREATE -> studentOrderCreate(session, request, requestId);
                case MessageTypes.STUDENT_ORDER_PAY -> studentOrderPay(session, request, requestId);
                case MessageTypes.STUDENT_ORDER_CANCEL -> studentOrderCancel(session, request, requestId);
                case MessageTypes.STUDENT_ORDER_CONFIRM -> studentOrderConfirm(session, request, requestId);
                case MessageTypes.STUDENT_ORDER_LIST -> studentOrderList(session, requestId);

                case MessageTypes.MERCHANT_SHOP_GET -> merchantShopGet(session, requestId);
                case MessageTypes.MERCHANT_SHOP_UPDATE -> merchantShopUpdate(session, request, requestId);
                case MessageTypes.MERCHANT_CATEGORY_LIST -> merchantCategoryList(session, requestId);
                case MessageTypes.MERCHANT_CATEGORY_SAVE -> merchantCategorySave(session, request, requestId);
                case MessageTypes.MERCHANT_CATEGORY_DELETE -> merchantCategoryDelete(session, request, requestId);
                case MessageTypes.MERCHANT_PRODUCT_LIST -> merchantProductList(session, requestId);
                case MessageTypes.MERCHANT_PRODUCT_SAVE -> merchantProductSave(session, request, requestId);
                case MessageTypes.MERCHANT_PRODUCT_DELETE -> merchantProductDelete(session, request, requestId);
                case MessageTypes.MERCHANT_PRODUCT_ON_SALE -> merchantProductOnSale(session, request, requestId);
                case MessageTypes.MERCHANT_STOCK_UPDATE -> merchantStockUpdate(session, request, requestId);
                case MessageTypes.MERCHANT_ORDER_LIST -> merchantOrderList(session, requestId);
                case MessageTypes.MERCHANT_ORDER_ACCEPT -> merchantOrderAccept(session, request, requestId);
                case MessageTypes.MERCHANT_ORDER_REJECT -> merchantOrderReject(session, request, requestId);
                case MessageTypes.MERCHANT_ORDER_PREPARE -> merchantOrderPrepare(session, request, requestId);
                case MessageTypes.MERCHANT_STATS -> merchantStats(session, requestId);

                case MessageTypes.RIDER_STATUS_UPDATE -> riderStatusUpdate(session, request, requestId);
                case MessageTypes.RIDER_AVAILABLE_ORDERS -> riderAvailableOrders(session, requestId);
                case MessageTypes.RIDER_CURRENT_TASK -> riderCurrentTask(session, requestId);
                case MessageTypes.RIDER_ORDER_CLAIM -> riderOrderClaim(session, request, requestId);
                case MessageTypes.RIDER_ORDER_PICKUP -> riderOrderPickup(session, request, requestId);
                case MessageTypes.RIDER_ORDER_DELIVER -> riderOrderDeliver(session, request, requestId);
                case MessageTypes.RIDER_HISTORY -> riderHistory(session, requestId);

                case MessageTypes.MAP_LOAD -> mapLoad(session, requestId);
                default -> throw new BusinessException(ErrorCode.INVALID_REQUEST, "未知消息类型: " + type);
            };
        } catch (BusinessException e) {
            return Response.error(requestId, e.getErrorCode(), e.getMessage());
        } catch (Exception e) {
            LOG.error("处理请求失败，type={}", type, e);
            return Response.error(requestId, ErrorCode.INTERNAL_ERROR, ErrorCode.INTERNAL_ERROR.getMessage());
        }
    }

    private Response login(ClientSession session, Request request, String requestId) {
        LoginRequest data = parse(request, LoginRequest.class);
        UserProfile profile = authService.login(data.username, data.password);
        session.setProfile(profile);
        return Response.ok(requestId, profile);
    }

    private Response logout(ClientSession session, String requestId) {
        session.clearProfile();
        return Response.ok(requestId, null);
    }

    private Response me(ClientSession session, String requestId) {
        UserProfile profile = requireAny(session);
        UserProfile latest = authService.me(profile.id);
        session.setProfile(latest);
        return Response.ok(requestId, latest);
    }

    private Response studentProductList(ClientSession session, String requestId) {
        requireRole(session, Role.STUDENT);
        return Response.ok(requestId, orderService.listAvailableProducts());
    }

    private Response studentAddressList(ClientSession session, String requestId) {
        UserProfile profile = requireRole(session, Role.STUDENT);
        return Response.ok(requestId, orderService.listAddresses(profile.id));
    }

    private Response studentOrderCreate(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.STUDENT);
        OrderCreateRequest data = parse(request, OrderCreateRequest.class);
        return Response.ok(requestId, orderService.createOrder(profile.id, data));
    }

    private Response studentOrderPay(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.STUDENT);
        OrderActionRequest data = parse(request, OrderActionRequest.class);
        Order order = orderService.payOrder(profile.id, data.orderNo);
        pushService.orderEvent(order, "PAID");
        return Response.ok(requestId, order);
    }

    private Response studentOrderCancel(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.STUDENT);
        OrderActionRequest data = parse(request, OrderActionRequest.class);
        Order order = orderService.cancelOrder(profile.id, data.orderNo);
        pushService.orderEvent(order, "CANCELLED");
        return Response.ok(requestId, order);
    }

    private Response studentOrderConfirm(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.STUDENT);
        OrderActionRequest data = parse(request, OrderActionRequest.class);
        Order order = orderService.confirmReceipt(profile.id, data.orderNo);
        pushService.orderEvent(order, "COMPLETED");
        return Response.ok(requestId, order);
    }

    private Response studentOrderList(ClientSession session, String requestId) {
        UserProfile profile = requireRole(session, Role.STUDENT);
        return Response.ok(requestId, orderService.listOrders(profile.id));
    }

    private Response merchantShopGet(ClientSession session, String requestId) {
        UserProfile profile = requireRole(session, Role.MERCHANT);
        return Response.ok(requestId, merchantService.getShop(profile.merchantId));
    }

    private Response merchantShopUpdate(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.MERCHANT);
        ShopUpdateRequest data = parse(request, ShopUpdateRequest.class);
        return Response.ok(requestId, merchantService.updateShop(profile.merchantId, data));
    }

    private Response merchantCategoryList(ClientSession session, String requestId) {
        UserProfile profile = requireRole(session, Role.MERCHANT);
        return Response.ok(requestId, productService.listCategories(profile.merchantId));
    }

    private Response merchantCategorySave(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.MERCHANT);
        CategorySaveRequest data = parse(request, CategorySaveRequest.class);
        return Response.ok(requestId, productService.saveCategory(profile.merchantId, data));
    }

    private Response merchantCategoryDelete(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.MERCHANT);
        IdRequest data = parse(request, IdRequest.class);
        productService.deleteCategory(profile.merchantId, data.id);
        return Response.ok(requestId, null);
    }

    private Response merchantProductList(ClientSession session, String requestId) {
        UserProfile profile = requireRole(session, Role.MERCHANT);
        return Response.ok(requestId, productService.listMerchantProducts(profile.merchantId));
    }

    private Response merchantProductSave(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.MERCHANT);
        ProductSaveRequest data = parse(request, ProductSaveRequest.class);
        return Response.ok(requestId, productService.saveProduct(profile.merchantId, data));
    }

    private Response merchantProductDelete(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.MERCHANT);
        ProductIdRequest data = parse(request, ProductIdRequest.class);
        productService.deleteProduct(profile.merchantId, data.productId);
        return Response.ok(requestId, null);
    }

    private Response merchantProductOnSale(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.MERCHANT);
        ProductStatusRequest data = parse(request, ProductStatusRequest.class);
        return Response.ok(requestId, productService.setOnSale(profile.merchantId, data.productId, data.onSale));
    }

    private Response merchantStockUpdate(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.MERCHANT);
        StockUpdateRequest data = parse(request, StockUpdateRequest.class);
        return Response.ok(requestId, productService.updateStock(profile.merchantId, data.productId, data.stock));
    }

    private Response merchantOrderList(ClientSession session, String requestId) {
        UserProfile profile = requireRole(session, Role.MERCHANT);
        return Response.ok(requestId, merchantOrderService.listOrders(profile.merchantId));
    }

    private Response merchantOrderAccept(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.MERCHANT);
        OrderActionRequest data = parse(request, OrderActionRequest.class);
        Order order = merchantOrderService.accept(profile.merchantId, data.orderNo);
        pushService.orderEvent(order, "ACCEPTED");
        return Response.ok(requestId, order);
    }

    private Response merchantOrderReject(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.MERCHANT);
        OrderActionRequest data = parse(request, OrderActionRequest.class);
        Order order = merchantOrderService.reject(profile.merchantId, data.orderNo);
        pushService.orderEvent(order, "REJECTED");
        return Response.ok(requestId, order);
    }

    private Response merchantOrderPrepare(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.MERCHANT);
        OrderActionRequest data = parse(request, OrderActionRequest.class);
        Order order = merchantOrderService.prepare(profile.merchantId, data.orderNo);
        pushService.orderEvent(order, "PREPARED");
        return Response.ok(requestId, order);
    }

    private Response merchantStats(ClientSession session, String requestId) {
        UserProfile profile = requireRole(session, Role.MERCHANT);
        return Response.ok(requestId, merchantOrderService.stats(profile.merchantId));
    }

    private Response riderStatusUpdate(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.RIDER);
        RiderStatusRequest data = parse(request, RiderStatusRequest.class);
        deliveryService.updateOnline(profile.riderId, data.online);
        profile.online = data.online;
        return Response.ok(requestId, profile);
    }

    private Response riderAvailableOrders(ClientSession session, String requestId) {
        UserProfile profile = requireRole(session, Role.RIDER);
        return Response.ok(requestId, deliveryService.listAvailableOrders(profile.riderId));
    }

    private Response riderCurrentTask(ClientSession session, String requestId) {
        UserProfile profile = requireRole(session, Role.RIDER);
        return Response.ok(requestId, deliveryService.currentTask(profile.riderId));
    }

    private Response riderOrderClaim(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.RIDER);
        OrderActionRequest data = parse(request, OrderActionRequest.class);
        Order order = deliveryService.claimOrder(profile.riderId, data.orderNo);
        pushService.orderEvent(order, "CLAIMED");
        return Response.ok(requestId, order);
    }

    private Response riderOrderPickup(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.RIDER);
        OrderActionRequest data = parse(request, OrderActionRequest.class);
        Order order = deliveryService.pickupOrder(profile.riderId, data.orderNo);
        pushService.orderEvent(order, "PICKED_UP");
        return Response.ok(requestId, order);
    }

    private Response riderOrderDeliver(ClientSession session, Request request, String requestId) {
        UserProfile profile = requireRole(session, Role.RIDER);
        OrderActionRequest data = parse(request, OrderActionRequest.class);
        Order order = deliveryService.deliverOrder(profile.riderId, data.orderNo);
        pushService.orderEvent(order, "DELIVERED");
        return Response.ok(requestId, order);
    }

    private Response riderHistory(ClientSession session, String requestId) {
        UserProfile profile = requireRole(session, Role.RIDER);
        return Response.ok(requestId, deliveryService.history(profile.riderId));
    }

    private Response mapLoad(ClientSession session, String requestId) {
        requireAny(session);
        return Response.ok(requestId, mapService.loadMap());
    }

    private UserProfile requireAny(ClientSession session) {
        UserProfile profile = session.getProfile();
        if (profile == null) {
            throw new BusinessException(ErrorCode.AUTH_FAILED, "请先登录");
        }
        return profile;
    }

    private UserProfile requireRole(ClientSession session, Role expected) {
        UserProfile profile = requireAny(session);
        if (profile.role != expected) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权限执行该操作");
        }
        return profile;
    }

    private <T> T parse(Request request, Class<T> type) {
        if (request.getData() == null || request.getData().isJsonNull()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "请求数据不能为空");
        }
        T value = JsonUtil.fromJson(request.getData(), type);
        if (value == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "请求数据格式错误");
        }
        return value;
    }
}
