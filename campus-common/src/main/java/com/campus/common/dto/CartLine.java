package com.campus.common.dto;

/** 购物车中的一行：商品和数量。 */
public record CartLine(long productId, int quantity) {
}
