package com.campus.delivery.common.dto;

/**
 * 商品上下架请求。
 */
public class ProductStatusRequest {

    public long productId;
    public boolean onSale;

    public ProductStatusRequest() {
    }

    public ProductStatusRequest(long productId, boolean onSale) {
        this.productId = productId;
        this.onSale = onSale;
    }
}
