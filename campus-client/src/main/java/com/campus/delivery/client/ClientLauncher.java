package com.campus.delivery.client;

import javafx.application.Application;

/**
 * 独立启动类：避免直接从 JavaFX Application 子类启动时在 IDEA 中报
 * "JavaFX runtime components are missing"。
 */
public final class ClientLauncher {

    private ClientLauncher() {
    }

    public static void main(String[] args) {
        Application.launch(ClientApp.class, args);
    }
}
