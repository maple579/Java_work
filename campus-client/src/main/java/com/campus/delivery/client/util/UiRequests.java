package com.campus.delivery.client.util;

import com.campus.delivery.client.ClientApp;
import com.campus.delivery.common.protocol.Response;
import javafx.application.Platform;

import java.lang.reflect.Type;
import java.util.function.Consumer;

/**
 * 网络请求到 JavaFX 线程回调的统一封装。
 */
public final class UiRequests {

    private UiRequests() {
    }

    public static <T> void request(String type, Object data, Class<T> dataType, Consumer<T> onSuccess, Consumer<String> onError) {
        request(type, data, (Type) dataType, onSuccess, onError);
    }

    public static <T> void request(String type, Object data, Type dataType, Consumer<T> onSuccess, Consumer<String> onError) {
        ClientApp.connection().request(type, data).whenComplete((response, error) -> Platform.runLater(() -> {
            if (error != null) {
                onError.accept(rootMessage(error));
                return;
            }
            if (response == null) {
                onError.accept("服务器未返回数据");
                return;
            }
            if (!response.isOk()) {
                onError.accept(response.getMessage());
                return;
            }
            try {
                T value = dataType == null ? null : response.dataAs(dataType);
                onSuccess.accept(value);
            } catch (RuntimeException e) {
                onError.accept("解析服务器响应失败：" + rootMessage(e));
            }
        }));
    }

    public static void action(String type, Object data, Runnable onSuccess, Consumer<String> onError) {
        request(type, data, Object.class, ignored -> onSuccess.run(), onError);
    }

    private static String rootMessage(Throwable error) {
        Throwable current = error;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.isBlank() ? current.getClass().getSimpleName() : message;
    }
}
