package com.campus.server.student;

import com.campus.common.dto.CartLine;
import com.campus.common.dto.Empty;
import com.campus.common.dto.IdReq;
import com.campus.common.dto.PlaceOrderReq;
import com.campus.common.dto.RechargeReq;
import com.campus.common.dto.UserInfo;
import com.campus.common.model.Order;
import com.campus.common.model.OrderItem;
import com.campus.common.model.OrderStatus;
import com.campus.common.model.Product;
import com.campus.common.model.Role;
import com.campus.common.model.Shop;
import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import com.campus.server.core.HandlerRegistry;
import com.campus.server.core.Session;
import com.campus.server.db.Db;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 先把 schema.sql 和 data.sql 中的库名都换成 campus_delivery_test 再导入。
 * CAMPUS_DB_URL 指向此测试库时运行。每次用两名学生和一个独立档口测试。
 */
@EnabledIfEnvironmentVariable(named = "CAMPUS_DB_URL", matches = "jdbc:mysql://[^/]+/campus_delivery_test(\\?.*)?")
class StudentModuleTest {
    private final HandlerRegistry registry = new HandlerRegistry();
    private final Session alice = Session.loggedIn(901, "test_c1", Role.STUDENT);
    private final Session bob = Session.loggedIn(902, "test_c2", Role.STUDENT);
    private Connection conn;
    private boolean dataReady;

    @BeforeEach
    void prepare() throws SQLException {
        new StudentModule().register(registry);
        conn = Db.open();
        assertEquals("campus_delivery_test", conn.getCatalog());
        conn.setAutoCommit(false);
        update("""
                INSERT INTO users (id, username, password_hash, display_name, role, balance) VALUES
                (901, 'test_c1', '', '同学甲', 'STUDENT', 100),
                (902, 'test_c2', '', '同学乙', 'STUDENT', 100),
                (903, 'test_c3', '', '测试商家', 'MERCHANT', 0)
                """);
        update("INSERT INTO shops (id, owner_id, name, pickup_node_id) VALUES (901, 903, '测试档口', 2)");
        update("""
                INSERT INTO products (id, shop_id, name, price, stock, on_sale) VALUES
                (901, 901, '鸡丁饭', 15.50, 10, 1),
                (902, 901, '酸梅汤', 4.00, 1, 1),
                (903, 901, '炒面', 12.00, 5, 0)
                """);
        conn.commit();
        conn.setAutoCommit(true);
        dataReady = true;
    }

    @AfterEach
    void cleanUp() throws SQLException {
        try (Connection db = conn) {
            if (dataReady) {
                db.setAutoCommit(false);
                update("DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE student_id IN (901, 902))");
                update("DELETE FROM orders WHERE student_id IN (901, 902)");
                update("DELETE FROM products WHERE shop_id = 901");
                update("DELETE FROM shops WHERE id = 901");
                update("DELETE FROM users WHERE id IN (901, 902, 903)");
                db.commit();
            }
        }
    }

    @Test
    void rechargeEmptyAccountAndRetryPayment() throws SQLException {
        update("UPDATE users SET balance = 0 WHERE id = 901");
        CartLine dish = new CartLine(901, 1);
        assertEquals(ResultCode.INSUFFICIENT_BALANCE, buy(alice, dish).code());
        Message result = call(alice, MessageType.RECHARGE, new RechargeReq(new BigDecimal("20.50")));
        assertEquals(ResultCode.OK, result.code(), result.message());
        UserInfo user = Json.fromTree(result.data(), UserInfo.class);
        assertEquals(alice.userId(), user.id());
        assertEquals(new BigDecimal("20.50"), user.balance());
        assertEquals(ResultCode.OK, buy(alice, dish).code());
        assertEquals("5.00", value("SELECT balance FROM users WHERE id = 901"));
        assertEquals("100.00", value("SELECT balance FROM users WHERE id = 902"));
    }

    @Test
    void rejectInvalidOrUnauthorizedRecharge() throws SQLException {
        for (String amount : List.of("0", "-5", "0.001", "99999999.99", "100000000")) {
            assertEquals(ResultCode.BAD_REQUEST, call(alice, MessageType.RECHARGE, new RechargeReq(new BigDecimal(amount))).code());
        }
        assertEquals(ResultCode.BAD_REQUEST, call(alice, MessageType.RECHARGE, new RechargeReq(null)).code());
        RechargeReq req = new RechargeReq(BigDecimal.ONE);
        assertEquals(ResultCode.NOT_LOGGED_IN, call(new Session(), MessageType.RECHARGE, req).code());
        for (Role role : List.of(Role.MERCHANT, Role.RIDER)) {
            assertEquals(ResultCode.FORBIDDEN, call(Session.loggedIn(903, "test_c3", role), MessageType.RECHARGE, req).code());
        }
        checkUnchanged();
    }

    @Test
    void reserveRoomForPossibleRefund() throws SQLException {
        assertEquals(ResultCode.OK, buy(alice, new CartLine(901, 1)).code());
        RechargeReq tooMuch = new RechargeReq(new BigDecimal("99999900.00"));
        assertEquals(ResultCode.BAD_REQUEST, call(alice, MessageType.RECHARGE, tooMuch).code());
        assertEquals("84.50", value("SELECT balance FROM users WHERE id = 901"));
    }

    @Test
    void concurrentRechargesBothCount() throws Exception {
        var start = new CyclicBarrier(2);
        Callable<ResultCode> recharge = () -> {
            start.await();
            return call(alice, MessageType.RECHARGE, new RechargeReq(new BigDecimal("0.01"))).code();
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(recharge);
            var second = pool.submit(recharge);
            assertEquals(ResultCode.OK, first.get());
            assertEquals(ResultCode.OK, second.get());
        }
        assertEquals("100.02", value("SELECT balance FROM users WHERE id = 901"));
    }

    @Test
    void showOnlyOnSaleProductsInSelectedShop() {
        Message shopsReply = call(alice, MessageType.LIST_SHOPS, Empty.INSTANCE);
        assertEquals(ResultCode.OK, shopsReply.code());
        List<Shop> shops = Json.fromTree(shopsReply.data(), MessageType.LIST_SHOPS.responseType());
        assertTrue(shops.contains(new Shop(901, 903, "测试档口", 2)));

        Message menu = call(alice, MessageType.LIST_PRODUCTS, new IdReq(901));
        assertEquals(ResultCode.OK, menu.code());
        List<Product> products = Json.fromTree(menu.data(), MessageType.LIST_PRODUCTS.responseType());
        assertEquals(2, products.size());
        assertTrue(products.contains(new Product(901, 901, "鸡丁饭", new BigDecimal("15.50"), 10, true)));
        assertTrue(products.contains(new Product(902, 901, "酸梅汤", new BigDecimal("4.00"), 1, true)));
    }

    @Test
    void payAndKeepOriginalPricesInHistory() throws SQLException {
        Message reply = buy(alice, new CartLine(901, 2), new CartLine(902, 1));
        assertEquals(ResultCode.OK, reply.code(), reply.message());
        Order order = Json.fromTree(reply.data(), Order.class);
        assertEquals(OrderStatus.WAITING_ACCEPT, order.status());
        assertEquals(8, order.destNodeId());
        assertEquals(new BigDecimal("35.00"), order.totalAmount());
        assertEquals(2, order.items().size());
        assertTrue(order.items().contains(new OrderItem(901, "鸡丁饭", new BigDecimal("15.50"), 2)));
        assertTrue(order.items().contains(new OrderItem(902, "酸梅汤", new BigDecimal("4.00"), 1)));
        assertEquals("65.00", value("SELECT balance FROM users WHERE id = 901"));
        assertEquals("8", value("SELECT stock FROM products WHERE id = 901"));
        assertEquals("0", value("SELECT stock FROM products WHERE id = 902"));

        update("UPDATE products SET price = 20, name = '套餐' WHERE id = 901");
        assertEquals(List.of(order), history(alice));
        assertTrue(history(bob).isEmpty());
    }

    @Test
    void insufficientBalanceRollsBack() throws SQLException {
        Message reply = buy(alice, new CartLine(901, 7));
        assertEquals(ResultCode.INSUFFICIENT_BALANCE, reply.code());
        checkUnchanged();
    }

    @Test
    void secondProductOutOfStockRollsBackWholeOrder() throws SQLException {
        Message reply = buy(alice, new CartLine(901, 1), new CartLine(902, 2));
        assertEquals(ResultCode.OUT_OF_STOCK, reply.code());
        checkUnchanged();
    }

    @Test
    void closedOrUnknownDestinationDoesNotCharge() throws SQLException {
        for (int dest : List.of(12, -1)) {
            var request = new PlaceOrderReq(901, dest, List.of(new CartLine(901, 1)));
            assertEquals(ResultCode.BAD_REQUEST, call(alice, MessageType.PLACE_ORDER, request).code());
            checkUnchanged();
        }
    }

    @Test
    void rejectInvalidCartLines() throws SQLException {
        // 下架的炒面、其他店的商品、非正数量都不能购买。
        for (CartLine line : List.of(new CartLine(903, 1), new CartLine(1, 1), new CartLine(901, -1))) {
            Message reply = buy(alice, line);
            assertNotEquals(ResultCode.OK, reply.code());
            assertNotEquals(ResultCode.ERROR, reply.code());
        }
        checkUnchanged();
    }

    @Test
    void onlyOwnerCanConfirmOnceAfterDelivery() throws SQLException {
        Message reply = buy(alice, new CartLine(901, 1));
        assertEquals(ResultCode.OK, reply.code());
        Order order = Json.fromTree(reply.data(), Order.class);
        IdReq id = new IdReq(order.id());
        assertEquals(ResultCode.INVALID_STATE, call(alice, MessageType.CONFIRM_RECEIPT, id).code());

        // 模拟骑手已送达，无需启动骑手端。
        update("UPDATE orders SET status = 'DELIVERED' WHERE student_id = 901");
        assertEquals(ResultCode.FORBIDDEN, call(bob, MessageType.CONFIRM_RECEIPT, id).code());
        assertEquals(ResultCode.OK, call(alice, MessageType.CONFIRM_RECEIPT, id).code());
        assertEquals(OrderStatus.COMPLETED, history(alice).getFirst().status());
        assertEquals(ResultCode.INVALID_STATE, call(alice, MessageType.CONFIRM_RECEIPT, id).code());
    }

    @Test
    void onlyOneStudentCanBuyLastDrink() throws Exception {
        // 两个线程都到达起跑线后，再各自发起一次下单。
        CyclicBarrier start = new CyclicBarrier(2);
        class Buyer implements Callable<ResultCode> {
            private final Session student;

            Buyer(Session student) {
                this.student = student;
            }

            @Override
            public ResultCode call() throws Exception {
                start.await();
                return buy(student, new CartLine(902, 1)).code();
            }
        }
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<ResultCode> first = pool.submit(new Buyer(alice));
            Future<ResultCode> second = pool.submit(new Buyer(bob));
            List<ResultCode> results = List.of(first.get(), second.get());
            assertTrue(results.contains(ResultCode.OK));
            assertTrue(results.contains(ResultCode.OUT_OF_STOCK));
            boolean aliceWon = results.getFirst() == ResultCode.OK;
            assertEquals(aliceWon ? "96.00" : "100.00", value("SELECT balance FROM users WHERE id = 901"));
            assertEquals(aliceWon ? "100.00" : "96.00", value("SELECT balance FROM users WHERE id = 902"));
        }
        assertEquals("0", value("SELECT stock FROM products WHERE id = 902"));
        assertEquals(1, history(alice).size() + history(bob).size());
    }

    private Message call(Session user, MessageType type, Object data) {
        return registry.dispatch(user, Message.request("test", type, Json.toTree(data)));
    }

    private Message buy(Session user, CartLine... lines) {
        return call(user, MessageType.PLACE_ORDER, new PlaceOrderReq(901, 8, List.of(lines)));
    }

    private List<Order> history(Session user) {
        Message reply = call(user, MessageType.MY_ORDERS, Empty.INSTANCE);
        assertEquals(ResultCode.OK, reply.code());
        return Json.fromTree(reply.data(), MessageType.MY_ORDERS.responseType());
    }

    private void checkUnchanged() throws SQLException {
        assertEquals("100.00", value("SELECT balance FROM users WHERE id = 901"));
        assertEquals("10", value("SELECT stock FROM products WHERE id = 901"));
        assertEquals("1", value("SELECT stock FROM products WHERE id = 902"));
        assertEquals("5", value("SELECT stock FROM products WHERE id = 903"));
        assertEquals("0", value("SELECT COUNT(*) FROM orders WHERE student_id = 901"));
    }

    private void update(String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }

    private String value(String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            assertTrue(rs.next());
            return rs.getString(1);
        }
    }
}
