package com.campus.server.core;

/**
 * 处理一种消息类型（课程知识点：接口及其实现）。
 *
 * @param <Q> 请求类型，与 MessageType.requestType() 一致
 * @param <R> 响应类型，与 MessageType.responseType() 一致
 */
@FunctionalInterface
public interface Handler<Q, R> {
    R handle(Session session, Q request) throws Exception;
}
