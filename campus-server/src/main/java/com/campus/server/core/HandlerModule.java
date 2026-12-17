package com.campus.server.core;

/** 每个成员的服务端功能打包成一个模块，在 register 里注册自己负责的消息类型。 */
public interface HandlerModule {
    void register(HandlerRegistry registry);
}
