package com.campus.delivery.common.dto;

/**
 * 通用编号请求（如删除分类）。
 */
public class IdRequest {

    public long id;

    public IdRequest() {
    }

    public IdRequest(long id) {
        this.id = id;
    }
}
