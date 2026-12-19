package com.campus.common.model;

import java.math.BigDecimal;

/** 商品（表 products）。 */
public record Product(long id, long shopId, String name, BigDecimal price, int stock, boolean onSale) {
}
