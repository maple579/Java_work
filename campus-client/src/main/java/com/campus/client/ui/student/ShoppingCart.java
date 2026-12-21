package com.campus.client.ui.student;

import com.campus.common.dto.Requests.CartLine;
import com.campus.common.model.Product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 每家店一个购物车。用商品编号查数量，价格和库存取自这家店的最新菜单。 */
class ShoppingCart {
    private List<Product> menu = List.of();
    private Map<Long, Integer> quantities = new HashMap<>();

    void setMenu(List<Product> products) {
        // 刷新后保留仍然在售的商品，数量不超过新库存。
        Map<Long, Integer> updated = new HashMap<>();
        for (Product product : products) {
            int count = Math.min(product.stock(), quantity(product));
            if (product.onSale() && count > 0) {
                updated.put(product.id(), count);
            }
        }
        menu = products;
        quantities = updated;
    }

    int quantity(Product product) {
        return quantities.getOrDefault(product.id(), 0);
    }

    void add(Product product) {
        int count = quantity(product);
        if (product.onSale() && count < product.stock()) {
            quantities.put(product.id(), count + 1);
        }
    }

    void subtract(Product product) {
        int count = quantity(product);
        if (count <= 1) {
            quantities.remove(product.id());
        } else {
            quantities.put(product.id(), count - 1);
        }
    }

    void clear() {
        quantities.clear();
    }

    BigDecimal total() {
        BigDecimal sum = BigDecimal.ZERO;
        for (Product product : menu) {
            int count = quantity(product);
            sum = sum.add(product.price().multiply(BigDecimal.valueOf(count)));
        }
        return sum;
    }

    List<CartLine> lines() {
        List<CartLine> result = new ArrayList<>();
        for (Product product : menu) {
            int count = quantity(product);
            if (count > 0) {
                result.add(new CartLine(product.id(), count));
            }
        }
        return result;
    }
}
