package com.campus.server.rider;

import com.campus.common.dto.CartLine;
import com.campus.common.dto.IdReq;
import com.campus.common.dto.PlaceOrderReq;
import com.campus.common.dto.SaveProductReq;
import com.campus.common.model.Order;
import com.campus.common.model.OrderStatus;
import com.campus.common.model.Product;
import com.campus.common.model.Role;
import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import com.campus.server.ServerMain;
import com.campus.server.core.HandlerRegistry;
import com.campus.server.core.Session;
import com.campus.server.db.Db;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

/** 只在单独的 campus_delivery_test 测试库运行，避免改动答辩演示数据库。 */
@EnabledIfEnvironmentVariable(named = "CAMPUS_DB_URL", matches = "jdbc:mysql://[^/]+/campus_delivery_test(\\?.*)?")
class DeliveryFlowTest {
    private boolean dataReady;
    private final Session student = Session.loggedIn(950, "d_student", Role.STUDENT);
    private final Session merchant = Session.loggedIn(951, "d_merchant", Role.MERCHANT);
    private final Session otherMerchant = Session.loggedIn(952, "d_other", Role.MERCHANT);
    private final Session riderA = Session.loggedIn(953, "d_rider_a", Role.RIDER);
    private final Session riderB = Session.loggedIn(954, "d_rider_b", Role.RIDER);
    private final HandlerRegistry registry = ServerMain.buildRegistry();

    @BeforeEach
    void prepare() throws Exception {
        Db.inTransaction(conn -> {
            assertEquals("campus_delivery_test", conn.getCatalog());
            update(conn, """
                    INSERT INTO users (id, username, password_hash, display_name, role, balance) VALUES
                    (950, 'd_student', '', '测试学生', 'STUDENT', 100),
                    (951, 'd_merchant', '', '测试商家', 'MERCHANT', 0),
                    (952, 'd_other', '', '其他商家', 'MERCHANT', 0),
                    (953, 'd_rider_a', '', '测试骑手甲', 'RIDER', 0),
                    (954, 'd_rider_b', '', '测试骑手乙', 'RIDER', 0)
                    """);
            update(conn, """
                    INSERT INTO shops (id, owner_id, name, pickup_node_id) VALUES
                    (950, 951, '测试商店', 2), (951, 952, '其他商店', 6)
                    """);
            update(conn, """
                    INSERT INTO products (id, shop_id, name, price, stock, on_sale) VALUES
                    (950, 950, '测试餐品', 15.00, 5, 1)
                    """);
            return null;
        });
        dataReady = true;
    }

    @AfterEach
    void cleanUp() throws Exception {
        if (!dataReady) return;
        Db.inTransaction(conn -> {
            assertEquals("campus_delivery_test", conn.getCatalog());
            update(conn, "DELETE FROM delivery_records WHERE order_id IN (SELECT id FROM orders WHERE student_id = 950)");
            update(conn, "DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE student_id = 950)");
            update(conn, "DELETE FROM orders WHERE student_id = 950");
            update(conn, "DELETE FROM products WHERE shop_id IN (950, 951)");
            update(conn, "DELETE FROM shops WHERE id IN (950, 951)");
            update(conn, "DELETE FROM users WHERE id BETWEEN 950 AND 954");
            return null;
        });
    }

    @Test
    void merchantCanSaveProductButNotOtherShopsProduct() {
        Message saved = call(merchant, MessageType.SAVE_PRODUCT,
                new SaveProductReq(null, "新商品", new BigDecimal("8.00"), 10, true));
        assertEquals(ResultCode.OK, saved.code(), saved.message());
        Product p = Json.fromTree(saved.data(), Product.class);
        assertEquals(950, p.shopId());
        SaveProductReq change = new SaveProductReq(p.id(), p.name(), p.price(), 7, false);
        assertEquals(ResultCode.FORBIDDEN, call(otherMerchant, MessageType.SAVE_PRODUCT, change).code());
        assertEquals(ResultCode.OK, call(merchant, MessageType.SAVE_PRODUCT, change).code());
        assertEquals(ResultCode.BAD_REQUEST, call(merchant, MessageType.SAVE_PRODUCT,
                new SaveProductReq(p.id(), p.name(), p.price(), -1, false)).code());
    }

    @Test
    void rejectSubCentPriceInsteadOfRounding() {
        var req = new SaveProductReq(null, "测试商品", new BigDecimal("0.001"), 1, true);
        assertEquals(ResultCode.BAD_REQUEST, call(merchant, MessageType.SAVE_PRODUCT, req).code());
    }

    @Test
    void rejectRefundsAndRestoresStockOnlyOnce() throws Exception {
        IdReq id = new IdReq(placeOrder().id());
        assertEquals(ResultCode.FORBIDDEN, call(otherMerchant, MessageType.REJECT_ORDER, id).code());
        assertEquals(ResultCode.OK, call(merchant, MessageType.REJECT_ORDER, id).code());
        assertEquals(ResultCode.INVALID_STATE, call(merchant, MessageType.REJECT_ORDER, id).code());
        assertEquals("100.00", value("SELECT balance FROM users WHERE id = 950"));
        assertEquals("5", value("SELECT stock FROM products WHERE id = 950"));
    }

    @Test
    void onlyOneRiderClaimsAndOnlyWinnerDelivers() throws Exception {
        IdReq id = new IdReq(placeOrder().id());
        assertEquals(ResultCode.OK, call(merchant, MessageType.ACCEPT_ORDER, id).code());
        assertEquals(ResultCode.INVALID_STATE, call(merchant, MessageType.ACCEPT_ORDER, id).code());
        assertEquals(ResultCode.OK, call(merchant, MessageType.FINISH_COOKING, id).code());
        CyclicBarrier barrier = new CyclicBarrier(2);
        ResultCode a;
        ResultCode b;
        try (var pool = Executors.newFixedThreadPool(2)) {
            var one = pool.submit(() -> { barrier.await(); return call(riderA, MessageType.CLAIM_ORDER, id).code(); });
            var two = pool.submit(() -> { barrier.await(); return call(riderB, MessageType.CLAIM_ORDER, id).code(); });
            a = one.get();
            b = two.get();
        }
        assertTrue(List.of(a, b).contains(ResultCode.OK));
        assertTrue(List.of(a, b).contains(ResultCode.ALREADY_CLAIMED));
        assertEquals("1", value("SELECT COUNT(*) FROM delivery_records WHERE order_id = " + id.id()));
        Session winner = a == ResultCode.OK ? riderA : riderB;
        Session loser = a == ResultCode.OK ? riderB : riderA;
        assertEquals(ResultCode.FORBIDDEN, call(loser, MessageType.CONFIRM_DELIVERED, id).code());
        Message delivered = call(winner, MessageType.CONFIRM_DELIVERED, id);
        assertEquals(ResultCode.OK, delivered.code(), delivered.message());
        assertEquals(OrderStatus.DELIVERED, Json.<Order>fromTree(delivered.data(), Order.class).status());
        assertEquals(ResultCode.OK, call(student, MessageType.CONFIRM_RECEIPT, id).code());

        Message reply = call(student, MessageType.MY_ORDERS, null);
        assertEquals(ResultCode.OK, reply.code());
        List<Order> orders = Json.fromTree(reply.data(), MessageType.MY_ORDERS.responseType());
        Order completed = orders.stream().filter(o -> o.id() == id.id()).findFirst().orElseThrow();
        assertEquals(OrderStatus.COMPLETED, completed.status());
        assertEquals(winner.userId(), completed.riderId());
        assertEquals(new BigDecimal("15.00"), completed.totalAmount());
    }

    private Order placeOrder() {
        Message result = call(student, MessageType.PLACE_ORDER, new PlaceOrderReq(950, 8, List.of(new CartLine(950, 1))));
        assertEquals(ResultCode.OK, result.code(), result.message());
        return Json.fromTree(result.data(), Order.class);
    }

    private Message call(Session session, MessageType type, Object req) {
        return registry.dispatch(session, Message.request("D-test", type, Json.toTree(req)));
    }

    private void update(Connection conn, String sql) throws SQLException {
        try (var ps = conn.prepareStatement(sql)) { ps.executeUpdate(); }
    }

    private String value(String sql) throws SQLException {
        return Db.withConnection(conn -> {
            try (var ps = conn.prepareStatement(sql); var rs = ps.executeQuery()) {
                assertTrue(rs.next());
                return rs.getString(1);
            }
        });
    }

}
