package com.campus.client.ui.admin;

import com.campus.common.model.Order;
import com.campus.common.model.OrderItem;
import com.campus.common.model.OrderStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** B05 CSV 导出。 */
class OrderCsvTest {

    @Test
    void oneLinePerOrder() {
        Order order = new Order(1, "20261217114501001", 1, 1, "第一食堂,家常小炒", null, 2, 9, "宿舍2栋",
                new BigDecimal("38.00"), OrderStatus.COMPLETED, "2026-12-17 11:45:01",
                List.of(new OrderItem(1, "宫保鸡丁饭", new BigDecimal("15.00"), 2),
                        new OrderItem(4, "酸辣土豆丝", new BigDecimal("8.00"), 1)));

        String[] lines = OrderCsv.toCsv(List.of(order)).split("\n");

        assertEquals(OrderCsv.HEADER, lines[0]);
        // 店铺名里有逗号，所以被引号包起来
        assertEquals("20261217114501001,\"第一食堂,家常小炒\",宿舍2栋,宫保鸡丁饭×2 酸辣土豆丝×1,38.00,已完成,2026-12-17 11:45:01",
                lines[1]);
    }

    @Test
    void quoteInsideCell() {
        assertEquals("abc", OrderCsv.cell("abc"));
        assertEquals("\"a\"\"b\"", OrderCsv.cell("a\"b"));
    }
}
