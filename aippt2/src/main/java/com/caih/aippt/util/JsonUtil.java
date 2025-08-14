package com.caih.aippt.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.SneakyThrows;

public class JsonUtil {

    public static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    static {
        OBJECT_MAPPER.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public static String serialize(Object object) {
        return serialize(object, false);
    }

    @SneakyThrows
    public static String serialize(Object object, boolean indent) {
        if (indent) {
            return OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(object);
        }
        return OBJECT_MAPPER.writeValueAsString(object);
    }

    @SneakyThrows
    public static byte[] serializeAsBytes(Object object) {
        return OBJECT_MAPPER.writeValueAsBytes(object);
    }

    @SneakyThrows
    public static <T> T deserialize(String string, Class<T> type) {
        return OBJECT_MAPPER.readValue(string, type);
    }

    @SneakyThrows
    public static <T> T deserialize(String string, TypeReference<T> typeReference) {
        return OBJECT_MAPPER.readValue(string, typeReference);
    }

    @SneakyThrows
    public static <T> T deserialize(byte[] bytes, Class<T> type) {
        return OBJECT_MAPPER.readValue(bytes, type);
    }

    @SneakyThrows
    public static <T> T deserialize(byte[] bytes, TypeReference<T> typeReference) {
        return OBJECT_MAPPER.readValue(bytes, typeReference);
    }

}
