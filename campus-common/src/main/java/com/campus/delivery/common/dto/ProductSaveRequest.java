package com.campus.delivery.common.dto;

import java.math.BigDecimal;

/**
 * 新增/编辑商品请求。imageBase64 为空表示不修改原图片。
 */
public class ProductSaveRequest {

    public Long id;
    public long categoryId;
    public String name;
    public BigDecimal price;
    public int stock;
    public String description;
    public boolean onSale;
    public String imageBase64;
    public String imageFileName;

    public ProductSaveRequest() {
    }
}
