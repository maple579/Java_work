package com.campus.client.ui.admin;

import com.campus.common.model.Order;
import com.campus.common.model.OrderItem;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** 把订单导出成 CSV 文件（负责人 B，任务 B05）。每个订单一行。 */
public final class OrderCsv {
    static final String HEADER = "订单号,店铺,收货地点,商品,金额,状态,下单时间";

    public static String toCsv(List<Order> orders) {
        StringBuilder sb = new StringBuilder(HEADER + "\n");
        for (Order o : orders) {
            sb.append(String.join(",",
                    o.orderNo(),
                    cell(o.shopName()),
                    cell(o.destNodeName()),
                    cell(itemsText(o)),
                    o.totalAmount().toPlainString(),
                    o.status().label(),
                    o.createdAt()));
            sb.append("\n");
        }
        return sb.toString();
    }

    /** 开头的 ﻿ 是 BOM 标记，让 Excel 认出这是 UTF-8，中文不乱码。 */
    public static void write(Path file, List<Order> orders) throws IOException {
        Files.writeString(file, "﻿" + toCsv(orders), StandardCharsets.UTF_8);
    }

    /** 例如 “宫保鸡丁饭×2 酸辣土豆丝×1”。 */
    static String itemsText(Order o) {
        List<String> parts = new ArrayList<>();
        for (OrderItem i : o.items()) {
            parts.add(i.productName() + "×" + i.quantity());
        }
        return String.join(" ", parts);
    }

    /** CSV 规则：内容里有逗号或引号时，整格用引号包起来，内部的引号写两次。 */
    static String cell(String value) {
        if (value.contains(",") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
