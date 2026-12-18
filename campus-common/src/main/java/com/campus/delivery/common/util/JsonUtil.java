package com.campus.delivery.common.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 统一 JSON 工具，服务端和客户端共用。
 */
public final class JsonUtil {

    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(LocalDateTime.class,
                    (JsonSerializer<LocalDateTime>) (src, type, context) ->
                            new JsonPrimitive(src.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)))
            .registerTypeAdapter(LocalDateTime.class,
                    (JsonDeserializer<LocalDateTime>) (json, type, context) -> {
                        String value = json.getAsString();
                        return value == null || value.isBlank() ? null : LocalDateTime.parse(value);
                    })
            .create();

    private JsonUtil() {
    }

    public static Gson gson() {
        return GSON;
    }

    public static String toJson(Object value) {
        return GSON.toJson(value);
    }

    public static <T> T fromJson(String json, Class<T> type) {
        return GSON.fromJson(json, type);
    }

    public static <T> T fromJson(JsonElement element, Class<T> type) {
        if (element == null || element.isJsonNull()) {
            return null;
        }
        return GSON.fromJson(element, type);
    }

    public static <T> T fromJson(JsonElement element, java.lang.reflect.Type type) {
        if (element == null || element.isJsonNull()) {
            return null;
        }
        return GSON.fromJson(element, type);
    }

    public static JsonElement toTree(Object value) {
        return GSON.toJsonTree(value);
    }
}
