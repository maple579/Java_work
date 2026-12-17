package com.campus.client;

import javafx.application.Application;

/** 客户端入口：离线假数据模式，不需要服务端和数据库，用来开发界面。 */
public final class MockClientMain {
    private MockClientMain() {
    }

    public static void main(String[] args) {
        ClientApp.mockMode = true;
        Application.launch(ClientApp.class, args);
    }
}
