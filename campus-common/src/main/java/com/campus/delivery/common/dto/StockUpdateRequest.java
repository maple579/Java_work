package com.campus.delivery.common.dto;

/**
 * 库存调整请求（绝对值）。
 */
public class StockUpdateRequest {

    public long productId;
    public int stock;

    public StockUpdateRequest() {
    }

    public StockUpdateRequest(long productId, int stock) {
        this.productId = productId;
        this.stock = stock;
    }
}
