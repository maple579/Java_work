package com.campus.delivery.common.dto;

/**
 * 骑手上下线请求。
 */
public class RiderStatusRequest {

    public boolean online;

    public RiderStatusRequest() {
    }

    public RiderStatusRequest(boolean online) {
        this.online = online;
    }
}
