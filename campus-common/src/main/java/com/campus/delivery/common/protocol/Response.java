package com.campus.delivery.common.protocol;

import com.campus.delivery.common.util.JsonUtil;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;

import java.lang.reflect.Type;

/**
 * 请求响应信封。requestId 与请求一致，便于客户端匹配异步请求。
 */
public class Response {

    private String requestId;
    private String code;
    private String message;
    private JsonElement data;

    public Response() {
    }

    public Response(String requestId, String code, String message, JsonElement data) {
        this.requestId = requestId;
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static Response ok(String requestId, Object data) {
        return new Response(requestId, ErrorCode.OK.name(), ErrorCode.OK.getMessage(), JsonUtil.toTree(data));
    }

    public static Response ok(String requestId, String message, Object data) {
        return new Response(requestId, ErrorCode.OK.name(), message, JsonUtil.toTree(data));
    }

    public static Response error(String requestId, ErrorCode code, String message) {
        return new Response(requestId, code.name(), message == null ? code.getMessage() : message, JsonNull.INSTANCE);
    }

    public boolean isOk() {
        return ErrorCode.OK.name().equals(code);
    }

    public <T> T dataAs(Class<T> type) {
        if (data == null || data.isJsonNull()) {
            return null;
        }
        return JsonUtil.gson().fromJson(data, type);
    }

    public <T> T dataAs(Type type) {
        if (data == null || data.isJsonNull()) {
            return null;
        }
        return JsonUtil.gson().fromJson(data, type);
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public JsonElement getData() {
        return data;
    }

    public void setData(JsonElement data) {
        this.data = data;
    }
}
