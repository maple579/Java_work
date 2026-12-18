package com.campus.delivery.common.protocol;

import com.google.gson.JsonElement;

/**
 * 服务端主动推送信封。
 */
public class PushMessage {

    private String type;
    private JsonElement data;

    public PushMessage() {
    }

    public PushMessage(String type, JsonElement data) {
        this.type = type;
        this.data = data;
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
