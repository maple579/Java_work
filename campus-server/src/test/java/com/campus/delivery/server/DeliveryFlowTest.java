package com.campus.delivery.server;

import com.campus.delivery.common.dto.CategorySaveRequest;
import com.campus.delivery.common.dto.MapData;
import com.campus.delivery.common.dto.MerchantStats;
import com.campus.delivery.common.dto.OrderCreateRequest;
import com.campus.delivery.common.dto.ProductSaveRequest;
import com.campus.delivery.common.dto.RiderStats;
import com.campus.delivery.common.dto.RiderTask;
import com.campus.delivery.common.dto.RouteResult;
import com.campus.delivery.common.dto.ShopUpdateRequest;
import com.campus.delivery.common.dto.UserProfile;
import com.campus.delivery.common.enums.OrderStatus;
import com.campus.delivery.common.enums.Role;
import com.campus.delivery.common.exception.BusinessException;
import com.campus.delivery.common.model.Category;
import com.campus.delivery.common.model.Merchant;
import com.campus.delivery.common.model.Order;
import com.campus.delivery.common.model.Product;
import com.campus.delivery.common.protocol.ErrorCode;
import com.campus.delivery.server.db.Db;
import com.campus.delivery.server.service.AuthService;
import com.campus.delivery.server.service.DeliveryService;
import com.campus.delivery.server.service.MapService;
import com.campus.delivery.server.service.MerchantOrderService;
import com.campus.delivery.server.service.MerchantService;
import com.campus.delivery.server.service.OrderService;
import com.campus.delivery.server.service.ProductService;
import org.h2.tools.RunScript;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 服务端集成测试：使用 H2 内存库（MySQL 模式）验证 D 相关业务与完整订单流程。
 */
class DeliveryFlowTest {

    @TempDir
    Path tempDir;

    private final AuthService authService = new AuthService();
    private final OrderService orderService = new OrderService();
    private final ProductService productService = new ProductService();
    private final MerchantService merchantService = new MerchantService();
    private final MerchantOrderService merchantOrderService = new MerchantOrderService();
    private final DeliveryService deliveryService = new DeliveryService();
    private final MapService mapService = new MapService();

    @BeforeEach
    void setUp() throws Exception {
        String dbName = "campus_test_" + UUID.randomUUID().toString().replace("-", "");
        System.setProperty("db.url", "jdbc:h2:mem:" + dbName
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;NON_KEYWORDS=USER,ROLE,VALUE;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000");
        System.setProperty("db.username", "sa");
        System.setProperty("db.password", "");
        System.setProperty("app.image.dir", tempDir.resolve("images").toString());
        Db.close();
        Db.init();
        try (Connection connection = Db.getConnection()) {
            executeScript(connection, "/h2-schema.sql");
            executeScript(connection, "/h2-seed.sql");
        }
    }

    @AfterEach
    void tearDown() {
        Db.close();
    }

    @Test
    void loginReturnsRoleProfileAndRejectsWrongPassword() {
        UserProfile student = authService.login("student01", "123456");
        assertEquals(Role.STUDENT, student.role);
        assertEquals(0, new BigDecimal("100.00").compareTo(student.balance));

        UserProfile merchant = authService.login("merchant01", "123456");
        assertEquals(Role.MERCHANT, merchant.role);
        assertNotNull(merchant.merchantId);
        assertNotNull(merchant.shopName);

        UserProfile rider = authService.login("rider01", "123456");
        assertEquals(Role.RIDER, rider.role);
        assertNotNull(rider.riderId);

        BusinessException error = assertThrows(BusinessException.class,
                () -> authService.login("student01", "wrong-password"));
        assertEquals(ErrorCode.AUTH_FAILED, error.getErrorCode());
    }

    @Test
    void orderLifecycleAndConcurrentClaim() throws Exception {
        UserProfile student = authService.login("student01", "123456");
        UserProfile merchant = authService.login("merchant01", "123456");
        UserProfile rider1 = authService.login("rider01", "123456");
        UserProfile rider2 = authService.login("rider02", "123456");
        deliveryService.updateOnline(rider1.riderId, true);
        deliveryService.updateOnline(rider2.riderId, true);

        OrderCreateRequest createRequest = new OrderCreateRequest();
        createRequest.productId = 2;
        createRequest.quantity = 2;
        createRequest.addressId = 1;
        Order order = orderService.createOrder(student.id, createRequest);
        assertEquals(OrderStatus.PENDING_PAYMENT, order.getStatus());
        assertEquals(0, new BigDecimal("30.00").compareTo(order.getGoodsAmount()));
        assertEquals(0, new BigDecimal("33.00").compareTo(order.getTotalAmount()));
        assertEquals(1, order.getItems().size());
        assertEquals(12, findProduct(merchant.merchantId, 2).getStock());

        Order paid = orderService.payOrder(student.id, order.getOrderNo());
        assertEquals(OrderStatus.PENDING_ACCEPT, paid.getStatus());
        assertEquals(10, findProduct(merchant.merchantId, 2).getStock());
        assertEquals(0, new BigDecimal("67.00").compareTo(authService.me(student.id).balance));

        Order accepted = merchantOrderService.accept(merchant.merchantId, order.getOrderNo());
        assertEquals(OrderStatus.PREPARING, accepted.getStatus());
        Order prepared = merchantOrderService.prepare(merchant.merchantId, order.getOrderNo());
        assertEquals(OrderStatus.PENDING_DELIVERY, prepared.getStatus());

        BusinessException notOwner = assertThrows(BusinessException.class,
                () -> deliveryService.pickupOrder(rider1.riderId, order.getOrderNo()));
        assertEquals(ErrorCode.FORBIDDEN, notOwner.getErrorCode());

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ClaimAttempt first;
        ClaimAttempt second;
        try {
            Future<ClaimAttempt> future1 = pool.submit(
                    () -> tryClaim(rider1.riderId, order.getOrderNo(), ready, start));
            Future<ClaimAttempt> future2 = pool.submit(
                    () -> tryClaim(rider2.riderId, order.getOrderNo(), ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            first = future1.get(10, TimeUnit.SECONDS);
            second = future2.get(10, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }

        long successCount = List.of(first, second).stream().filter(ClaimAttempt::success).count();
        List<ClaimAttempt> failures = List.of(first, second).stream().filter(attempt -> !attempt.success()).toList();
        assertEquals(1, successCount);
        assertEquals(1, failures.size());
        assertEquals(ErrorCode.ALREADY_CLAIMED, failures.get(0).errorCode());
        assertEquals(1, countRows("SELECT COUNT(*) FROM delivery_records WHERE order_id = ?", order.getId()));

        ClaimAttempt success = first.success() ? first : second;
        long winnerRiderId = success.riderId();
        UserProfile winnerProfile = winnerRiderId == rider1.riderId ? rider1 : rider2;
        UserProfile loserProfile = winnerRiderId == rider1.riderId ? rider2 : rider1;

        RiderTask task = deliveryService.currentTask(winnerRiderId);
        assertNotNull(task);
        assertNotNull(task.route);
        assertTrue(task.route.reachable);
        assertEquals(500.0, task.route.distanceMeters, 0.001);

        Order delivered = deliveryService.deliverOrder(winnerRiderId,
                deliveryService.pickupOrder(winnerRiderId, order.getOrderNo()).getOrderNo());
        assertEquals(OrderStatus.DELIVERED, delivered.getStatus());
        Order completed = orderService.confirmReceipt(student.id, order.getOrderNo());
        assertEquals(OrderStatus.COMPLETED, completed.getStatus());

        RiderStats riderStats = deliveryService.history(winnerRiderId);
        assertEquals(1, riderStats.completedOrderCount);
        assertEquals(0, new BigDecimal("3.00").compareTo(riderStats.totalIncome));
        assertEquals(0, new BigDecimal("3.00").compareTo(riderStats.walletIncome));
        assertEquals(0, new BigDecimal("3.00").compareTo(authService.me(winnerProfile.id).balance));
        assertEquals(0, new BigDecimal("0.00").compareTo(authService.me(loserProfile.id).balance));

        MerchantStats merchantStats = merchantOrderService.stats(merchant.merchantId);
        assertEquals(1, merchantStats.completedOrderCount);
        assertEquals(0, new BigDecimal("30.00").compareTo(merchantStats.turnover));
        assertEquals(0, new BigDecimal("33.00").compareTo(merchantStats.totalAmountTotal));

        // 重复支付和重复确认不能被重复扣款/入账
        Order payAgain = orderService.payOrder(student.id, order.getOrderNo());
        assertEquals(OrderStatus.COMPLETED, payAgain.getStatus());
        assertEquals(0, new BigDecimal("67.00").compareTo(authService.me(student.id).balance));
        orderService.confirmReceipt(student.id, order.getOrderNo());
        RiderStats statsAgain = deliveryService.history(winnerRiderId);
        assertEquals(0, new BigDecimal("3.00").compareTo(statsAgain.walletIncome));
        assertEquals(1, countRows(
                "SELECT COUNT(*) FROM wallet_transactions WHERE order_id = ? AND biz_type = 'PAY'",
                order.getId()));
        assertEquals(1, countRows(
                "SELECT COUNT(*) FROM wallet_transactions WHERE order_id = ? AND biz_type = 'RIDER_INCOME'",
                order.getId()));
    }

    @Test
    void rejectOrderRefundsOnceAndRestoresStock() throws Exception {
        UserProfile student = authService.login("student01", "123456");
        UserProfile merchant = authService.login("merchant01", "123456");

        OrderCreateRequest request = new OrderCreateRequest();
        request.productId = 3;
        request.quantity = 1;
        request.addressId = 1;
        Order order = orderService.createOrder(student.id, request);
        orderService.payOrder(student.id, order.getOrderNo());
        assertEquals(0, new BigDecimal("91.00").compareTo(authService.me(student.id).balance));
        assertEquals(19, findProduct(merchant.merchantId, 3).getStock());

        Order refunded = merchantOrderService.reject(merchant.merchantId, order.getOrderNo());
        assertEquals(OrderStatus.REFUNDED, refunded.getStatus());
        assertEquals(0, new BigDecimal("100.00").compareTo(authService.me(student.id).balance));
        assertEquals(20, findProduct(merchant.merchantId, 3).getStock());

        Order rejectedAgain = merchantOrderService.reject(merchant.merchantId, order.getOrderNo());
        assertEquals(OrderStatus.REFUNDED, rejectedAgain.getStatus());
        assertEquals(0, new BigDecimal("100.00").compareTo(authService.me(student.id).balance));
        assertEquals(1, countRows(
                "SELECT COUNT(*) FROM wallet_transactions WHERE order_id = ? AND biz_type = 'REFUND'",
                order.getId()));
        assertEquals(1, countRows(
                "SELECT COUNT(*) FROM wallet_transactions WHERE order_id = ? AND biz_type = 'PAY'",
                order.getId()));
    }

    @Test
    void paymentRollsBackStockWhenBalanceIsInsufficient() throws Exception {
        UserProfile student = authService.login("student01", "123456");
        UserProfile merchant = authService.login("merchant01", "123456");

        OrderCreateRequest request = new OrderCreateRequest();
        request.productId = 1;
        request.quantity = 6; // 6 * 18 + 3 = 111 > 100
        request.addressId = 1;
        Order order = orderService.createOrder(student.id, request);
        assertEquals(10, findProduct(merchant.merchantId, 1).getStock());

        BusinessException error = assertThrows(BusinessException.class,
                () -> orderService.payOrder(student.id, order.getOrderNo()));
        assertEquals(ErrorCode.INSUFFICIENT_BALANCE, error.getErrorCode());
        assertEquals(10, findProduct(merchant.merchantId, 1).getStock());
        assertEquals(0, new BigDecimal("100.00").compareTo(authService.me(student.id).balance));
        assertEquals(0, countRows("SELECT COUNT(*) FROM wallet_transactions WHERE order_id = ?", order.getId()));
        assertEquals(OrderStatus.PENDING_PAYMENT, orderService.listOrders(student.id).stream()
                .filter(item -> item.getId() == order.getId()).findFirst().orElseThrow().getStatus());
    }

    @Test
    void merchantProductShopAndCategoryManagement() throws Exception {
        UserProfile merchant = authService.login("merchant01", "123456");

        ShopUpdateRequest shopRequest = new ShopUpdateRequest();
        shopRequest.shopName = "测试店铺";
        shopRequest.open = false;
        Merchant shop = merchantService.updateShop(merchant.merchantId, shopRequest);
        assertEquals("测试店铺", shop.getShopName());
        assertFalse(shop.isOpen());

        shopRequest.open = true;
        merchantService.updateShop(merchant.merchantId, shopRequest);

        CategorySaveRequest categoryRequest = new CategorySaveRequest();
        categoryRequest.name = "测试分类";
        categoryRequest.sortOrder = 9;
        Category category = productService.saveCategory(merchant.merchantId, categoryRequest);
        assertNotNull(category.getId());

        ProductSaveRequest productRequest = new ProductSaveRequest();
        productRequest.categoryId = category.getId();
        productRequest.name = "测试商品";
        productRequest.price = new BigDecimal("9.90");
        productRequest.stock = 3;
        productRequest.description = "测试描述";
        productRequest.onSale = true;
        productRequest.imageBase64 = tinyPngBase64();
        productRequest.imageFileName = "tiny.png";
        Product product = productService.saveProduct(merchant.merchantId, productRequest);
        assertNotNull(product.getImagePath());
        assertTrue(Files.exists(Path.of(product.getImagePath())));

        ProductSaveRequest updateRequest = new ProductSaveRequest();
        updateRequest.id = product.getId();
        updateRequest.categoryId = category.getId();
        updateRequest.name = "测试商品-改";
        updateRequest.price = new BigDecimal("10.50");
        updateRequest.stock = 4;
        updateRequest.description = "修改后的描述";
        updateRequest.onSale = false;
        Product updated = productService.saveProduct(merchant.merchantId, updateRequest);
        assertEquals("测试商品-改", updated.getName());
        assertEquals(product.getImagePath(), updated.getImagePath());
        assertFalse(updated.isOnSale());
        assertEquals(4, updated.getStock());

        Product stockUpdated = productService.updateStock(merchant.merchantId, product.getId(), 7);
        assertEquals(7, stockUpdated.getStock());
        BusinessException negative = assertThrows(BusinessException.class,
                () -> productService.updateStock(merchant.merchantId, product.getId(), -1));
        assertEquals(ErrorCode.VALIDATION_FAILED, negative.getErrorCode());

        BusinessException inUse = assertThrows(BusinessException.class,
                () -> productService.deleteCategory(merchant.merchantId, category.getId()));
        assertEquals(ErrorCode.INVALID_STATE, inUse.getErrorCode());

        productService.deleteProduct(merchant.merchantId, product.getId());
        assertTrue(productService.listMerchantProducts(merchant.merchantId).stream()
                .noneMatch(item -> item.getId() == product.getId()));

        productService.deleteCategory(merchant.merchantId, category.getId());
        assertTrue(productService.listCategories(merchant.merchantId).stream()
                .noneMatch(item -> item.getId() == category.getId()));
    }

    @Test
    void deletingProductKeepsOrderItemSnapshot() throws Exception {
        UserProfile student = authService.login("student01", "123456");
        UserProfile merchant = authService.login("merchant01", "123456");

        OrderCreateRequest request = new OrderCreateRequest();
        request.productId = 4;
        request.quantity = 1;
        request.addressId = 1;
        Order order = orderService.createOrder(student.id, request);
        orderService.payOrder(student.id, order.getOrderNo());

        productService.deleteProduct(merchant.merchantId, 4);

        Order reloaded = orderService.listOrders(student.id).stream()
                .filter(item -> item.getId() == order.getId())
                .findFirst()
                .orElseThrow();
        assertEquals(1, reloaded.getItems().size());
        assertEquals("手抓饼", reloaded.getItems().get(0).getProductName());
        assertNull(reloaded.getItems().get(0).getProductId());
        assertEquals(0, new BigDecimal("8.00").compareTo(reloaded.getItems().get(0).getUnitPrice()));
        assertEquals(0, new BigDecimal("8.00").compareTo(reloaded.getGoodsAmount()));
    }

    @Test
    void mapRouteHandlesReachableSameAndUnreachableNodes() {
        MapData data = mapService.loadMap();
        assertTrue(data.nodes.size() >= 10);
        assertFalse(data.edges.isEmpty());

        RouteResult route = mapService.findRoute(4, 1);
        assertTrue(route.reachable);
        assertEquals(500.0, route.distanceMeters, 0.001);
        assertEquals(4L, route.nodeIds.get(0));
        assertEquals(1L, route.nodeIds.get(route.nodeIds.size() - 1));

        RouteResult same = mapService.findRoute(4, 4);
        assertTrue(same.reachable);
        assertEquals(0.0, same.distanceMeters, 0.001);

        RouteResult unreachable = mapService.findRoute(4, 999);
        assertFalse(unreachable.reachable);
    }

    private Product findProduct(long merchantId, long productId) {
        return productService.listMerchantProducts(merchantId).stream()
                .filter(product -> product.getId() == productId)
                .findFirst()
                .orElseThrow();
    }

    private ClaimAttempt tryClaim(long riderId, String orderNo, CountDownLatch ready, CountDownLatch start)
            throws InterruptedException {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) {
            return new ClaimAttempt(riderId, false, ErrorCode.INTERNAL_ERROR);
        }
        try {
            deliveryService.claimOrder(riderId, orderNo);
            return new ClaimAttempt(riderId, true, null);
        } catch (BusinessException e) {
            return new ClaimAttempt(riderId, false, e.getErrorCode());
        } catch (RuntimeException e) {
            return new ClaimAttempt(riderId, false, ErrorCode.INTERNAL_ERROR);
        }
    }

    private long countRows(String sql, Object... args) throws Exception {
        try (Connection connection = Db.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private void executeScript(Connection connection, String resource) throws Exception {
        try (InputStreamReader reader = new InputStreamReader(
                Objects.requireNonNull(getClass().getResourceAsStream(resource)), StandardCharsets.UTF_8)) {
            RunScript.execute(connection, reader);
        }
    }

    private String tinyPngBase64() throws Exception {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return Base64.getEncoder().encodeToString(out.toByteArray());
    }

    private record ClaimAttempt(long riderId, boolean success, ErrorCode errorCode) {
    }
}
