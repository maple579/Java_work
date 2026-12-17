package com.campus.common.model;

import java.math.BigDecimal;

/** 商品（表 products）。imageFile 是 images 目录下的文件名，可为 null。 */
public record Product(long id, long shopId, String name, BigDecimal price, int stock,
                      boolean onSale, String imageFile) {
}
