package com.campus.client;

import javafx.application.Application;

/**
 * 客户端入口：连接真实服务端。
 * 单独一个不继承 Application 的类作为 main，IDEA 直接运行时不会报 “JavaFX runtime components are missing”。
 */
public final class ClientMain {
    private ClientMain() {
    }

    public static void main(String[] args) {
        Application.launch(ClientApp.class, args);
    }
}
