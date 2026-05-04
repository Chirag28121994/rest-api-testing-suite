package com.api.framework.utils;

import com.api.framework.config.TestContext;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;

import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads test-data files from the classpath using a resolution chain:
 * <ol>
 *   <li>{@code testdata/{domain}/{env}/{region}/{lang}/{file}}</li>
 *   <li>{@code testdata/{domain}/{env}/{region}/{file}}</li>
 *   <li>{@code testdata/{domain}/{env}/{file}}</li>
 *   <li>{@code testdata/{domain}/{file}}</li>
 *   <li>{@code testdata/{file}}</li>
 * </ol>
 * Files may be JSON ({@code .json}) or YAML ({@code .yaml}/{@code .yml}).
 */
@Slf4j
public final class TestDataLoader {

    private static final ObjectMapper JSON_MAPPER = JsonUtils.getMapper();
    private static final ObjectMapper YAML_MAPPER =
            new ObjectMapper(new YAMLFactory());

    private static final ConcurrentHashMap<String, Object> CACHE =
            new ConcurrentHashMap<>();

    private TestDataLoader() {}

    // ─── Public API ──────────────────────────────────────────────────────────

    public static <T> T load(String filename, Class<T> clazz) {
        return load(filename, clazz, TestContext.get());
    }

    public static <T> T load(String filename, @NotNull Class<T> clazz, TestContext ctx) {
        String resolved = resolve(filename, ctx);
        @SuppressWarnings("unchecked")
        T cached = (T) CACHE.get(resolved + ":" + clazz.getName());
        if (cached != null) return cached;

        T value = loadFromClasspath(resolved, clazz);
        CACHE.put(resolved + ":" + clazz.getName(), value);
        return value;
    }

    public static Map<String, Object> loadAsMap(String filename) {
        return load(filename, new TypeReference<>() {});
    }

    public static <T> T load(String filename, TypeReference<T> ref) {
        String resolved = resolve(filename, TestContext.get());
        try (InputStream is = stream(resolved)) {
            if (is == null) throw new TestDataException("Not found: " + resolved);
            return isYaml(resolved)
                    ? YAML_MAPPER.readValue(is, ref)
                    : JSON_MAPPER.readValue(is, ref);
        } catch (Exception e) {
            throw new TestDataException("Failed loading " + resolved, e);
        }
    }

    // ─── Resolution chain ────────────────────────────────────────────────────

    private static String resolve(String filename, @NotNull TestContext ctx) {
        String domain = ctx.getDomain().getValue();
        String env    = ctx.getEnvironment().getValue();
        String region = ctx.getRegion().getCode();
        String lang   = ctx.getLanguage().getCode();

        String[] candidates = {
            "testdata/%s/%s/%s/%s/%s".formatted(domain, env, region, lang, filename),
            "testdata/%s/%s/%s/%s".formatted(domain, env, region, filename),
            "testdata/%s/%s/%s".formatted(domain, env, filename),
            "testdata/%s/%s".formatted(domain, filename),
            "testdata/%s".formatted(filename)
        };

        for (String path : candidates) {
            if (stream(path) != null) {
                log.debug("Resolved '{}' → '{}'", filename, path);
                return path;
            }
        }
        throw new TestDataException(
                "Test data file '%s' not found for ctx %s".formatted(filename, ctx));
    }

    private static <T> T loadFromClasspath(String path, Class<T> clazz) {
        try (InputStream is = stream(path)) {
            if (is == null) throw new TestDataException("Not found: " + path);
            return isYaml(path)
                    ? YAML_MAPPER.readValue(is, clazz)
                    : JSON_MAPPER.readValue(is, clazz);
        } catch (Exception e) {
            throw new TestDataException("Failed loading " + path, e);
        }
    }

    private static InputStream stream(String path) {
        return TestDataLoader.class.getClassLoader().getResourceAsStream(path);
    }

    private static boolean isYaml(@NotNull String path) {
        return path.endsWith(".yaml") || path.endsWith(".yml");
    }

    public static class TestDataException extends RuntimeException {
        public TestDataException(String msg) { super(msg); }
        public TestDataException(String msg, Throwable cause) { super(msg, cause); }
    }
}
