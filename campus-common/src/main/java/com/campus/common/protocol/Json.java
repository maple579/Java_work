package com.campus.common.protocol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.List;

/** 全项目共用的 JSON 工具，统一用这里的 Gson，不要自己 new。 */
public final class Json {
    public static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private Json() {
    }

    public static JsonElement toTree(Object value) {
        return value == null ? JsonNull.INSTANCE : GSON.toJsonTree(value);
    }

    public static <T> T fromTree(JsonElement element, Type type) {
        if (element == null || element.isJsonNull()) {
            return null;
        }
        return GSON.fromJson(element, type);
    }

    /** 序列化为一行，不含换行符。 */
    public static String toLine(Message message) {
        return GSON.toJson(message);
    }

    public static Message parseLine(String line) {
        return GSON.fromJson(line, Message.class);
    }

    public static Type listOf(Class<?> elementType) {
        return TypeToken.getParameterized(List.class, elementType).getType();
    }
}
