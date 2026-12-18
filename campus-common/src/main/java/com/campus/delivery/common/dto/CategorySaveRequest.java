package com.campus.delivery.common.dto;

/**
 * 分类新增/修改请求。
 */
public class CategorySaveRequest {

    public Long id;
    public String name;
    public int sortOrder;

    public CategorySaveRequest() {
    }
}
