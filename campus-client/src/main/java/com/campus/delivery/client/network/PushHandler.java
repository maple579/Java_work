package com.campus.delivery.client.network;

import com.campus.delivery.common.protocol.PushMessage;

/**
 * 服务端推送回调（在客户端读线程调用，更新 UI 时需切回 JavaFX 线程）。
 */
@FunctionalInterface
public interface PushHandler {

    void onPush(PushMessage pushMessage);
}
