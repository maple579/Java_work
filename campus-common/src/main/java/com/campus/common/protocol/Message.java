package com.campus.common.protocol;

import com.google.gson.JsonElement;

/**
 * 网络上传输的唯一消息格式，每条消息序列化为一行 UTF-8 JSON。
 * <ul>
 *   <li>请求：requestId、type、data</li>
 *   <li>响应：回传 requestId 和 type，加上 code、message、data</li>
 *   <li>推送：requestId 为 null，type 是推送类型</li>
 * </ul>
 */
public record Message(String requestId, MessageType type, ResultCode code, String message, JsonElement data) {

    public static Message request(String requestId, MessageType type, JsonElement data) {
        return new Message(requestId, type, null, null, data);
    }

    public static Message ok(String requestId, MessageType type, JsonElement data) {
        return new Message(requestId, type, ResultCode.OK, null, data);
    }

    public static Message fail(String requestId, MessageType type, ResultCode code, String message) {
        return new Message(requestId, type, code, message, null);
    }

    public static Message push(MessageType type, JsonElement data) {
        return new Message(null, type, ResultCode.OK, null, data);
    }

    public boolean isPush() {
        return requestId == null;
    }

    public boolean isOk() {
        return code == ResultCode.OK;
    }
}
