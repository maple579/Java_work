package com.campus.server.core;

import com.campus.common.dto.Requests.Empty;
import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import com.google.gson.JsonParseException;

import java.util.EnumMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/** 根据消息类型检查权限、解析参数并调用对应的处理方法。 */
public class HandlerRegistry {
    private static final Logger LOG = Logger.getLogger(HandlerRegistry.class.getName());

    private final Map<MessageType, Handler<?, ?>> handlers = new EnumMap<>(MessageType.class);

    public <Q, R> void register(MessageType type, Handler<Q, R> handler) {
        if (type.isPush()) {
            throw new IllegalArgumentException("推送类型不能注册处理器: " + type);
        }
        if (handlers.putIfAbsent(type, handler) != null) {
            throw new IllegalStateException("消息类型重复注册: " + type);
        }
    }

    @SuppressWarnings("unchecked")
    public Message dispatch(Session session, Message request) {
        MessageType type = request.type();
        String id = request.requestId();
        if (type == null || type.isPush()) {
            return Message.fail(id, type, ResultCode.BAD_REQUEST, "未知的消息类型");
        }
        if (!type.isPublic()) {
            if (!session.isLoggedIn()) {
                return Message.fail(id, type, ResultCode.NOT_LOGGED_IN, "请先登录");
            }
            if (!type.roles().contains(session.role())) {
                return Message.fail(id, type, ResultCode.FORBIDDEN, "当前角色无权执行该操作");
            }
        }
        Handler<Object, Object> handler = (Handler<Object, Object>) handlers.get(type);
        if (handler == null) {
            return Message.fail(id, type, ResultCode.NOT_IMPLEMENTED,
                    "功能尚未实现：" + type);
        }
        try {
            Object body = Json.fromTree(request.data(), type.requestType());
            if (body == null && type.requestType() == Empty.class) {
                body = Empty.INSTANCE;
            }
            if (body == null) {
                return Message.fail(id, type, ResultCode.BAD_REQUEST, "请求缺少数据");
            }
            Object result = handler.handle(session, body);
            return Message.ok(id, type, Json.toTree(result));
        } catch (BizException e) {
            return Message.fail(id, type, e.code(), e.getMessage());
        } catch (JsonParseException e) {
            return Message.fail(id, type, ResultCode.BAD_REQUEST, "请求数据格式错误");
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "处理 " + type + " 时出错", e);
            return Message.fail(id, type, ResultCode.ERROR, "服务器内部错误");
        }
    }
}
