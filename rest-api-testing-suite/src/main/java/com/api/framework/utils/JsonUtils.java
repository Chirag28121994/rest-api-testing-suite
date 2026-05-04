package com.api.framework.utils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * JSON serialisation / deserialisation utilities.
 */
@Slf4j
public final class JsonUtils {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private JsonUtils() {}

    public static String toJson(Object obj) {
        try { return MAPPER.writeValueAsString(obj); }
        catch (Exception e) { throw new JsonException("Serialisation failed", e); }
    }

    public static String toPrettyJson(Object obj) {
        try { return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(obj); }
        catch (Exception e) { throw new JsonException("Pretty serialisation failed", e); }
    }

    public static <T> T fromJson(String json, Class<T> clazz) {
        try { return MAPPER.readValue(json, clazz); }
        catch (Exception e) { throw new JsonException("Deserialisation failed for " + clazz, e); }
    }

    public static <T> T fromJson(String json, TypeReference<T> ref) {
        try { return MAPPER.readValue(json, ref); }
        catch (Exception e) { throw new JsonException("Deserialisation failed", e); }
    }

    public static JsonNode toNode(String json) {
        try { return MAPPER.readTree(json); }
        catch (Exception e) { throw new JsonException("Parse failed", e); }
    }

    public static Map<String, Object> toMap(String json) {
        return fromJson(json, new TypeReference<>() {});
    }

    public static <T> List<T> toList(String json, Class<T> clazz) {
        try {
            return MAPPER.readValue(json,
                    MAPPER.getTypeFactory().constructCollectionType(List.class, clazz));
        } catch (Exception e) { throw new JsonException("List deserialisation failed", e); }
    }

    public static <T> T fromClasspath(String resourcePath, Class<T> clazz) {
        try (InputStream is = JsonUtils.class.getClassLoader()
                .getResourceAsStream(resourcePath)) {
            if (is == null) throw new FileNotFoundException(
                    "Resource not found: " + resourcePath);
            return MAPPER.readValue(is, clazz);
        } catch (Exception e) {
            throw new JsonException("Failed to load " + resourcePath, e);
        }
    }

    public static ObjectMapper getMapper() { return MAPPER; }

    public static class JsonException extends RuntimeException {
        public JsonException(String msg, Throwable cause) { super(msg, cause); }
    }
}
