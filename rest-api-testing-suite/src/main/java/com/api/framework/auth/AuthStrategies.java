package com.api.framework.auth;

import com.api.framework.config.EnvironmentConfig;
import com.api.framework.config.EnvironmentConfig.AuthCredentials;
import com.api.framework.config.TestContext;
import com.api.framework.constants.FrameworkConstants;
import io.restassured.specification.RequestSpecification;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import static io.restassured.RestAssured.given;

/**
 * Concrete {@link AuthStrategy} implementations.
 *
 * <p>All implementations are package-private; callers obtain instances via
 * {@link AuthStrategyFactory}.
 */
public final class AuthStrategies {

    private AuthStrategies() {}

    // ─── 1. No-Auth ─────────────────────────────────────────────────────────

    static final class NoAuthStrategy implements AuthStrategy {
        @Override public void apply(RequestSpecification spec) { /* nothing */ }
    }

    // ─── 2. Basic Auth ───────────────────────────────────────────────────────

    @Slf4j
    static final class BasicAuthStrategy implements AuthStrategy {
        @Override
        public void apply(RequestSpecification spec) {
            TestContext ctx = TestContext.get();
            AuthCredentials creds = EnvironmentConfig.getCredentials(
                    ctx.getEnvironment(), ctx.getRegion(),
                    ctx.getUserType().getRole(), ctx.getAuthType().getValue());
            log.debug("Applying Basic auth for user '{}'", creds.getUsername());
            spec.auth().preemptive().basic(creds.getUsername(), creds.getPassword());
        }
    }

    // ─── 3. Bearer / JWT ─────────────────────────────────────────────────────

    @Slf4j
    static final class BearerJwtStrategy implements AuthStrategy {
        @Override
        public void apply(RequestSpecification spec) {
            TestContext ctx = TestContext.get();
            AuthCredentials creds = EnvironmentConfig.getCredentials(
                    ctx.getEnvironment(), ctx.getRegion(),
                    ctx.getUserType().getRole(), ctx.getAuthType().getValue());
            String token = creds.getToken();
            log.debug("Applying Bearer JWT for userType '{}'", ctx.getUserType());
            spec.header(FrameworkConstants.AUTHORIZATION,
                    FrameworkConstants.BEARER_PREFIX + token);
        }
    }

    // ─── 4. OAuth2 Client Credentials ────────────────────────────────────────

    @Slf4j
    static final class OAuth2ClientCredentialsStrategy implements AuthStrategy {

        private final TokenCache cache = TokenCache.getInstance();

        @Override
        public void apply(RequestSpecification spec) {
            TestContext ctx = TestContext.get();
            String cacheKey = buildCacheKey(ctx);
            String token = cache.get(cacheKey);

            if (token == null) {
                token = fetchToken(ctx);
                cache.put(cacheKey, token, 3600,
                        FrameworkConstants.TOKEN_EXPIRY_BUFFER_S);
            }

            log.debug("Applying OAuth2 client_credentials token");
            spec.header(FrameworkConstants.AUTHORIZATION,
                    FrameworkConstants.BEARER_PREFIX + token);
        }

        private String fetchToken(@NotNull TestContext ctx) {
            AuthCredentials creds = EnvironmentConfig.getCredentials(
                    ctx.getEnvironment(), ctx.getRegion(),
                    ctx.getUserType().getRole(), ctx.getAuthType().getValue());

            String tokenUrl = EnvironmentConfig.getTokenUrl(
                    ctx.getEnvironment(), ctx.getRegion());

            log.info("Fetching OAuth2 token from {}", tokenUrl);

            var response = given()
                    .contentType(FrameworkConstants.APPLICATION_FORM)
                    .formParam("grant_type", "client_credentials")
                    .formParam("client_id", creds.getClientId())
                    .formParam("client_secret", creds.getClientSecret())
                    .post(tokenUrl);

            if (response.getStatusCode() != 200) {
                throw new AuthException("OAuth2 token request failed: "
                        + response.getStatusCode() + " " + response.getBody().asString());
            }

            return response.jsonPath().getString("access_token");
        }

        @NotNull
        @Contract("_ -> new")
        private String buildCacheKey(@NotNull TestContext ctx) {
            return String.join(":",
                    ctx.getEnvironment().getValue(),
                    ctx.getRegion().getCode(),
                    ctx.getUserType().getRole(),
                    ctx.getAuthType().getValue());
        }
    }

    // ─── 5. OAuth2 Auth Code (token pre-provisioned) ─────────────────────────

    @Slf4j
    static final class OAuth2AuthCodeStrategy implements AuthStrategy {
        @Override
        public void apply(@NotNull RequestSpecification spec) {
            TestContext ctx = TestContext.get();
            AuthCredentials creds = EnvironmentConfig.getCredentials(
                    ctx.getEnvironment(), ctx.getRegion(),
                    ctx.getUserType().getRole(), ctx.getAuthType().getValue());
            log.debug("Applying OAuth2 auth_code token");
            spec.header(FrameworkConstants.AUTHORIZATION,
                    FrameworkConstants.BEARER_PREFIX + creds.getToken());
        }
    }

    // ─── 6. API Key – Header ─────────────────────────────────────────────────

    @Slf4j
    static final class ApiKeyHeaderStrategy implements AuthStrategy {
        @Override
        public void apply(RequestSpecification spec) {
            TestContext ctx = TestContext.get();
            AuthCredentials creds = EnvironmentConfig.getCredentials(
                    ctx.getEnvironment(), ctx.getRegion(),
                    ctx.getUserType().getRole(), ctx.getAuthType().getValue());
            log.debug("Applying API Key header");
            spec.header(FrameworkConstants.X_API_KEY, creds.getApiKey());
        }
    }

    // ─── 7. API Key – Query Param ────────────────────────────────────────────

    @Slf4j
    static final class ApiKeyQueryStrategy implements AuthStrategy {
        @Override
        public void apply(RequestSpecification spec) {
            TestContext ctx = TestContext.get();
            AuthCredentials creds = EnvironmentConfig.getCredentials(
                    ctx.getEnvironment(), ctx.getRegion(),
                    ctx.getUserType().getRole(), ctx.getAuthType().getValue());
            log.debug("Applying API Key query param");
            spec.queryParam("api_key", creds.getApiKey());
        }
    }

    // ─── 8. HMAC ─────────────────────────────────────────────────────────────

    @Slf4j
    static final class HmacStrategy implements AuthStrategy {

        private static final String HMAC_ALGO = "HmacSHA256";

        @Override
        public void apply(RequestSpecification spec) {
            TestContext ctx = TestContext.get();
            AuthCredentials creds = EnvironmentConfig.getCredentials(
                    ctx.getEnvironment(), ctx.getRegion(),
                    ctx.getUserType().getRole(), ctx.getAuthType().getValue());

            String nonce     = UUID.randomUUID().toString();
            String timestamp = String.valueOf(Instant.now().getEpochSecond());
            String message   = creds.getKeyId() + nonce + timestamp;
            String signature = sign(message, creds.getSecret());

            spec.header("X-Key-Id",    creds.getKeyId())
                .header("X-Nonce",     nonce)
                .header("X-Timestamp", timestamp)
                .header("X-Signature", signature);

            log.debug("Applying HMAC auth with keyId '{}'", creds.getKeyId());
        }

        private String sign(String message, String secret) {
            try {
                Mac mac = Mac.getInstance(HMAC_ALGO);
                mac.init(new SecretKeySpec(
                        secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGO));
                byte[] raw = mac.doFinal(
                        message.getBytes(StandardCharsets.UTF_8));
                return Base64.getEncoder().encodeToString(raw);
            } catch (Exception e) {
                throw new AuthException("HMAC signing failed", e);
            }
        }
    }
}
