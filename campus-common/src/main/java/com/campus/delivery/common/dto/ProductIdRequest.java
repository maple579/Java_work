package com.campus.delivery.common.dto;

/**
 * 以商品编号为参数的请求。
 */
public class ProductIdRequest {

    public long productId;

    public ProductIdRequest() {
    }

    public ProductIdRequest(long productId) {
        this.productId = productId;
    }
}
