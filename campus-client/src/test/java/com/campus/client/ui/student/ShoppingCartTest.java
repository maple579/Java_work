package com.campus.client.ui.student;

import com.campus.common.dto.CartLine;
import com.campus.common.model.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShoppingCartTest {
    private final Product rice = new Product(1, 1, "鸡丁饭", new BigDecimal("15.50"), 2, true, null);
    private final Product soup = new Product(2, 1, "酸梅汤", new BigDecimal("4.20"), 1, true, null);
    private final Product offSale = new Product(3, 1, "炒饭", new BigDecimal("8.00"), 5, false, null);
    private final List<Product> menu = List.of(rice, soup, offSale);

    @Test
    void searchAndSort() {
        assertEquals(List.of(rice), MenuPane.filter(menu, " 饭 ", 0));
        assertEquals(List.of(soup, rice), MenuPane.filter(menu, "", 1));
        assertEquals(List.of(rice, soup), MenuPane.filter(menu, "", 2));
        assertTrue(MenuPane.filter(menu, "面", 0).isEmpty());
    }

    @Test
    void changeQuantityAndPayByProductId() {
        ShoppingCart cart = new ShoppingCart();
        cart.setMenu(menu);
        cart.add(rice);
        cart.add(rice);
        cart.add(soup);
        cart.add(soup);
        cart.add(offSale);
        assertEquals(List.of(new CartLine(1, 2), new CartLine(2, 1)), cart.lines());
        assertEquals(new BigDecimal("35.20"), cart.total());
        cart.subtract(rice);
        cart.subtract(soup);
        assertEquals(List.of(new CartLine(1, 1)), cart.lines());
        assertEquals(new BigDecimal("15.50"), cart.total());
        cart.clear();
        assertTrue(cart.lines().isEmpty());
    }

    @Test
    void offsettingPriceChangesStillRequireReview() {
        ShoppingCart cart = new ShoppingCart();
        cart.setMenu(menu);
        cart.add(rice);
        cart.add(soup);
        var before = cart.items();
        BigDecimal total = cart.total();
        cart.setMenu(List.of(
                new Product(1, 1, "鸡丁饭", new BigDecimal("16.50"), 2, true, null),
                new Product(2, 1, "酸梅汤", new BigDecimal("3.20"), 1, true, null)));
        assertEquals(total, cart.total());
        assertNotEquals(before, cart.items());
    }

    @Test
    void refreshUsesNewPriceAndStockAndRemovesMissingProducts() {
        ShoppingCart cart = new ShoppingCart();
        cart.setMenu(menu);
        cart.add(rice);
        cart.add(rice);
        cart.add(soup);
        Product lastRice = new Product(1, 1, "鸡丁饭", new BigDecimal("13.00"), 1, true, null);
        cart.setMenu(List.of(lastRice));
        assertEquals(List.of(new CartLine(1, 1)), cart.lines());
        assertEquals(new BigDecimal("13.00"), cart.total());
    }
}
