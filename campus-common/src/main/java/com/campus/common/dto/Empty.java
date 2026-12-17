package com.campus.common.dto;

/** 无参数的请求或无内容的响应。 */
public record Empty() {
    public static final Empty INSTANCE = new Empty();
}
