package com.api.framework.report;

import com.api.framework.config.TestContext;
import com.api.framework.model.ApiResponse;
import io.qameta.allure.Allure;
import io.qameta.allure.model.Label;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Convenience wrappers around the Allure Java API for attaching
 * request/response payloads and tagging tests with context dimensions.
 */
@Slf4j
public final class AllureManager {

    private AllureManager() {}

    // ─── Labels ───────────────────────────────────────────────────────────────

    /** Tag the current test with all active TestContext dimensions. */
    public static void attachContextLabels() {
        try {
            TestContext ctx = TestContext.get();
            Allure.label("environment", ctx.getEnvironment().getValue());
            Allure.label("region",      ctx.getRegion().getCode());
            Allure.label("domain",      ctx.getDomain().getValue());
            Allure.label("language",    ctx.getLanguage().getCode());
            Allure.label("userType",    ctx.getUserType().getRole());
            Allure.label("authType",    ctx.getAuthType().getValue());
            Allure.label("correlationId", ctx.getCorrelationId());
        } catch (Exception e) {
            log.debug("Could not attach context labels: {}", e.getMessage());
        }
    }

    // ─── Response attachment ──────────────────────────────────────────────────

    public static void attachResponse(@NotNull ApiResponse response) {
        String title = "[%s %s] → %d".formatted(
                response.getHttpMethod(), response.getRequestUrl(),
                response.getStatusCode());

        attachText(title + " – Body", response.getBody());
        attachText(title + " – Headers", formatHeaders(response));
        Allure.label("responseTime", response.responseTimeMs() + "ms");
    }

    public static void attachRequestBody(String name, Object body) {
        if (body == null) return;
        attachText("Request: " + name,
                body instanceof String s ? s : body.toString());
    }

    public static void attachText(String name, String content) {
        if (content == null || content.isBlank()) return;
        Allure.addAttachment(name, "text/plain",
                new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)),
                "txt");
    }

    public static void attachJson(String name, String json) {
        if (json == null || json.isBlank()) return;
        Allure.addAttachment(name, "application/json",
                new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)),
                "json");
    }

    public static void step(String description) {
        Allure.step(description);
    }

    // ─── Internals ────────────────────────────────────────────────────────────

    @NotNull
    private static String formatHeaders(@NotNull ApiResponse response) {
        var sb = new StringBuilder();
        response.getHeaders().forEach((k, v) -> sb.append(k).append(": ").append(v).append("\n"));
        return sb.toString();
    }

    public static void updateStep(String description) {
        Optional<String> uuid = Optional.ofNullable(testContext.get().getTestUuid());
        if (uuid.isPresent()) {
            Allure.getLifecycle().updateTestCase(uuid.get(), tc -> tc.setName(description));
        } else {
            // Log a clean warning instead of letting Allure throw an Exception
            System.out.println("Warning: Allure UUID not found for current thread.");
        }
    }
}
