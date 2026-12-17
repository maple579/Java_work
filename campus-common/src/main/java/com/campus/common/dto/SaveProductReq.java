package com.campus.common.dto;

import java.math.BigDecimal;

/**
 * 商家新增或修改商品。id 为 null 表示新增，否则修改。
 * 商品不删除，只通过 onSale 上下架，以免影响历史订单。
 */
public record SaveProductReq(Long id, String name, BigDecimal price, int stock,
                             boolean onSale, String imageFile) {
}
