package com.campus.delivery.common.model;

/**
 * 商品分类。
 */
public class Category {

    private long id;
    private long merchantId;
    private String name;
    private int sortOrder;

    public Category() {
    }

    public Category(long id, long merchantId, String name, int sortOrder) {
        this.id = id;
        this.merchantId = merchantId;
        this.name = name;
        this.sortOrder = sortOrder;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getMerchantId() {
        return merchantId;
    }

    public void setMerchantId(long merchantId) {
        this.merchantId = merchantId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }
}
