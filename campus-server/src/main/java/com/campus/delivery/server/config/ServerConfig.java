package com.campus.delivery.server.config;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 服务端本地配置：端口、图片目录。
 */
public final class ServerConfig {

    private ServerConfig() {
    }

    public static int port() {
        String value = System.getProperty("server.port");
        if (value == null || value.isBlank()) {
            value = System.getenv("SERVER_PORT");
        }
        if (value == null || value.isBlank()) {
            return 18888;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return 18888;
        }
    }

    public static Path imageDir() {
        String value = System.getProperty("app.image.dir");
        if (value == null || value.isBlank()) {
            value = System.getenv("APP_IMAGE_DIR");
        }
        if (value == null || value.isBlank()) {
            return Paths.get(System.getProperty("user.dir"), "data", "images").toAbsolutePath().normalize();
        }
        return Paths.get(value).toAbsolutePath().normalize();
    }
}
