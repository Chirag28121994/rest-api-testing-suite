package com.api.framework.config;

import com.api.framework.enums.Domain;
import com.api.framework.enums.Environment;
import com.api.framework.enums.Region;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;

import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads environment / region / domain-specific configuration from
 * {@code config/{env}-{region}.yaml} files found on the classpath.
 *
 * <p>Results are memoised so YAML is parsed only once per (env, region) pair.
 */
@Slf4j
public final class EnvironmentConfig {

    private static final ObjectMapper YAML_MAPPER =
            new ObjectMapper(new YAMLFactory());

    /** Cache: "env-region" → parsed config root. */
    private static final ConcurrentHashMap<String, ConfigRoot> CACHE =
            new ConcurrentHashMap<>();

    private EnvironmentConfig() {}

    // ─── Public API ──────────────────────────────────────────────────────────

    public static String getBaseUrl(Environment env, Region region, @NotNull Domain domain) {
        return root(env, region).getDomains()
                .getOrDefault(domain.getValue(),
                        root(env, region).getDefaultBaseUrl());
    }

    public static String getTokenUrl(Environment env, Region region) {
        return root(env, region).getAuth().getTokenUrl();
    }

    public static AuthCredentials getCredentials(Environment env, Region region,
                                                  String userType, String authType) {
        ConfigRoot r = root(env, region);
        Map<String, Map<String, AuthCredentials>> byAuth = r.getCredentials();
        return byAuth
                .getOrDefault(authType, Map.of())
                .getOrDefault(userType, AuthCredentials.empty());
    }

    public static int getConnectionTimeout(Environment env, Region region) {
        return root(env, region).getTimeouts().getConnectionMs();
    }

    public static int getReadTimeout(Environment env, Region region) {
        return root(env, region).getTimeouts().getReadMs();
    }

    // ─── Internal ────────────────────────────────────────────────────────────

    private static ConfigRoot root(@NotNull Environment env, @NotNull Region region) {
        String key = env.getValue() + "-" + region.getCode();
        return CACHE.computeIfAbsent(key, k -> load(env, region));
    }

    private static ConfigRoot load(@NotNull Environment env, @NotNull Region region) {
        String path = "config/" + env.getValue() + "-" + region.getCode() + ".yaml";
        log.info("Loading config from classpath: {}", path);
        try (InputStream is = Thread.currentThread()
                .getContextClassLoader().getResourceAsStream(path)) {
            if (is == null) {
                log.warn("Config file not found: {}. Using defaults.", path);
                return ConfigRoot.defaults(env, region);
            }
            return YAML_MAPPER.readValue(is, ConfigRoot.class);
        } catch (Exception e) {
            log.error("Failed to parse config: {}", path, e);
            return ConfigRoot.defaults(env, region);
        }
    }

    // ─── Inner model classes ──────────────────────────────────────────────────

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ConfigRoot {
        private String defaultBaseUrl;
        private Map<String, String> domains = Map.of();
        private AuthConfig auth = new AuthConfig();
        private TimeoutConfig timeouts = new TimeoutConfig();
        /** credentials[authType][userType] */
        private Map<String, Map<String, AuthCredentials>> credentials = Map.of();

        static ConfigRoot defaults(Environment env, Region region) {
            ConfigRoot r = new ConfigRoot();
            r.defaultBaseUrl = "https://api-" + env.getValue()
                    + "." + region.getCode() + ".example.com";
            return r;
        }
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AuthConfig {
        private String tokenUrl = "";
        private String apiKeyHeaderName = "X-API-Key";
        private String apiKeyQueryParam = "api_key";
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TimeoutConfig {
        private int connectionMs = 10_000;
        private int readMs = 30_000;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AuthCredentials {
        private String username;
        private String password;
        private String clientId;
        private String clientSecret;
        private String apiKey;
        private String token;
        private String keyId;
        private String secret;

        static AuthCredentials empty() { return new AuthCredentials(); }
    }
}
