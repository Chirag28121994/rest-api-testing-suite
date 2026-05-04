package com.api.framework.config;

import com.api.framework.enums.*;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Immutable per-test context carrying all multi-dimensional parameters.
 * Stored in a {@link ThreadLocal} so parallel tests are fully isolated.
 */
@Getter
@Builder
@ToString
public final class TestContext {

    // ─── Dimensions ───────────────────────────────────────────────────────────
    private final Environment environment;
    private final Region      region;
    private final Domain      domain;
    private final Language    language;
    private final UserType    userType;
    private final AuthType    authType;

    /** Unique id for this test run – used in X-Correlation-Id. */
    @Builder.Default
    private final String correlationId = UUID.randomUUID().toString();

    // ─── ThreadLocal registry ─────────────────────────────────────────────────
    private static final ThreadLocal<TestContext> CONTEXT = new ThreadLocal<>();

    public static void set(TestContext ctx) { CONTEXT.set(ctx); }

    @NotNull
    public static TestContext get() {
        TestContext ctx = CONTEXT.get();
        if (ctx == null) throw new IllegalStateException(
                "TestContext not initialised for thread: " + Thread.currentThread().getName());
        return ctx;
    }

    public static void clear() { CONTEXT.remove(); }

    // ─── Convenience factory ──────────────────────────────────────────────────

    /**
     * Build a context from system-property / environment variable overrides,
     * falling back to sensible defaults so developers can run locally with
     * minimal configuration.
     */
    public static TestContext fromSystemProperties() {
        return TestContext.builder()
                .environment(Environment.fromString(
                        System.getProperty("env", "dev")))
                .region(Region.fromString(
                        System.getProperty("region", "us")))
                .domain(Domain.fromString(
                        System.getProperty("domain", "user-management")))
                .language(Language.fromString(
                        System.getProperty("language", "en")))
                .userType(UserType.fromString(
                        System.getProperty("userType", "standard")))
                .authType(AuthType.fromString(
                        System.getProperty("authType", "bearer_jwt")))
                .build();
    }
}
