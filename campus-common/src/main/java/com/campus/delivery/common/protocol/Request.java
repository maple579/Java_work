package com.campus.delivery.common.protocol;

import com.google.gson.JsonElement;

/**
 * 一行 JSON 的请求信封。
 */
public class Request {

    private String requestId;
    private String type;
    private JsonElement data;

    public Request() {
    }

    public Request(String requestId, String type, JsonElement data) {
        this.requestId = requestId;
        this.type = type;
        this.data = data;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public JsonElement getData() {
        return data;
    }

    public void setData(JsonElement data) {
        this.data = data;
    }
}
