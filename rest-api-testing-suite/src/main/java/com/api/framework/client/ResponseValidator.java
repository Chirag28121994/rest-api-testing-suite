package com.api.framework.client;

import com.api.framework.model.ApiResponse;
import io.restassured.module.jsv.JsonSchemaValidator;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.testng.asserts.SoftAssert;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Fluent, chainable response validator.
 *
 * <p>Supports both <em>hard</em> assertions (fail-fast) and
 * <em>soft</em> assertions (collect all failures then assert at end).
 *
 * <pre>{@code
 * ResponseValidator.of(response)
 *     .statusCode(200)
 *     .responseTimeLessThan(500)
 *     .hasHeader("Content-Type", "application/json")
 *     .bodyContains("userId")
 *     .jsonPath("$.status", "ACTIVE")
 *     .validateAll();   // throws if any soft assertion failed
 * }</pre>
 */
@Slf4j
public final class ResponseValidator {

    private final ApiResponse response;
    private final SoftAssert  softAssert = new SoftAssert();
    private final List<String> validationLog = new ArrayList<>();

    private ResponseValidator(ApiResponse response) {
        this.response = response;
    }

    @NotNull
    @Contract("_ -> new")
    public static ResponseValidator of(ApiResponse response) {
        return new ResponseValidator(response);
    }

    // ─── Status ───────────────────────────────────────────────────────────────

    public ResponseValidator statusCode(int expected) {
        record("statusCode=%d".formatted(expected));
        softAssert.assertEquals(response.getStatusCode(), expected,
                "Expected status %d but got %d".formatted(expected, response.getStatusCode()));
        return this;
    }

    @Contract("_ -> this")
    public ResponseValidator statusCodeIn(@NotNull int... codes) {
        boolean found = false;
        for (int c : codes) if (response.getStatusCode() == c) { found = true; break; }
        record("statusCodeIn=%s".formatted(java.util.Arrays.toString(codes)));
        softAssert.assertTrue(found,
                "Status %d not in expected set %s"
                        .formatted(response.getStatusCode(), java.util.Arrays.toString(codes)));
        return this;
    }

    public ResponseValidator is2xxSuccessful() {
        record("is2xxSuccessful");
        softAssert.assertTrue(response.isSuccess(),
                "Expected 2xx but got " + response.getStatusCode());
        return this;
    }

    public ResponseValidator is4xxClientError() {
        record("is4xxClientError");
        int sc = response.getStatusCode();
        softAssert.assertTrue(sc >= 400 && sc < 500,
                "Expected 4xx but got " + sc);
        return this;
    }

    // ─── Performance ─────────────────────────────────────────────────────────

    public ResponseValidator responseTimeLessThan(long maxMs) {
        record("responseTime<" + maxMs + "ms");
        softAssert.assertTrue(response.responseTimeMs() < maxMs,
                "Response time %dms exceeded SLA of %dms"
                        .formatted(response.responseTimeMs(), maxMs));
        return this;
    }

    // ─── Headers ─────────────────────────────────────────────────────────────

    public ResponseValidator hasHeader(String name) {
        record("hasHeader=" + name);
        softAssert.assertNotNull(response.header(name),
                "Expected header '%s' to be present".formatted(name));
        return this;
    }

    public ResponseValidator hasHeader(String name, String expectedValue) {
        record("header[%s]=%s".formatted(name, expectedValue));
        String actual = response.header(name);
        softAssert.assertNotNull(actual, "Header '%s' missing".formatted(name));
        softAssert.assertTrue(actual.contains(expectedValue),
                "Header '%s': expected '%s' but got '%s'"
                        .formatted(name, expectedValue, actual));
        return this;
    }

    public ResponseValidator hasCorrelationId() {
        return hasHeader("X-Correlation-Id");
    }

    // ─── Body ─────────────────────────────────────────────────────────────────

    public ResponseValidator bodyContains(String substring) {
        record("bodyContains=" + substring);
        softAssert.assertTrue(response.getBody().contains(substring),
                "Body does not contain: " + substring);
        return this;
    }

    public ResponseValidator bodyNotEmpty() {
        record("bodyNotEmpty");
        softAssert.assertTrue(response.getBody() != null
                        && !response.getBody().isBlank(),
                "Body is empty or null");
        return this;
    }

    public ResponseValidator jsonPath(String path, Object expectedValue) {
        record("jsonPath[%s]=%s".formatted(path, expectedValue));
        Object actual = response.jsonPath().get(path);
        softAssert.assertEquals(actual, expectedValue,
                "JsonPath '%s': expected '%s' but got '%s'"
                        .formatted(path, expectedValue, actual));
        return this;
    }

    public ResponseValidator jsonPathNotNull(String path) {
        record("jsonPathNotNull=" + path);
        softAssert.assertNotNull(response.jsonPath().get(path),
                "JsonPath '%s' is null".formatted(path));
        return this;
    }

    public ResponseValidator jsonPathMatches(String path, Predicate<Object> predicate,
                                              String description) {
        record("jsonPathMatches[%s]: %s".formatted(path, description));
        Object actual = response.jsonPath().get(path);
        softAssert.assertTrue(predicate.test(actual),
                "JsonPath '%s' value '%s' did not match: %s"
                        .formatted(path, actual, description));
        return this;
    }

    // ─── Schema ───────────────────────────────────────────────────────────────

    /**
     * Validate the response body against a JSON schema on the classpath.
     *
     * @param schemaClasspath e.g. {@code "schemas/user-response.json"}
     */
    public ResponseValidator matchesJsonSchema(String schemaClasspath) {
        record("jsonSchema=" + schemaClasspath);
        try {
            response.getRawResponse().then()
                    .body(JsonSchemaValidator.matchesJsonSchemaInClasspath(schemaClasspath));
        } catch (AssertionError ae) {
            softAssert.fail("Schema validation failed [" + schemaClasspath + "]: "
                    + ae.getMessage());
        }
        return this;
    }

    // ─── Custom ───────────────────────────────────────────────────────────────

    public ResponseValidator satisfies(Predicate<ApiResponse> predicate, String description) {
        record("custom: " + description);
        softAssert.assertTrue(predicate.test(response), description);
        return this;
    }

    // ─── Terminal ─────────────────────────────────────────────────────────────

    /**
     * Assert all collected validations. Call once at end of validation chain.
     */
    public void validateAll() {
        log.debug("Validating {} assertions for {} {}",
                validationLog.size(), response.getHttpMethod(), response.getRequestUrl());
        softAssert.assertAll();
    }

    /**
     * Hard-assert status code (short-circuit, no soft collect).
     */
    public ResponseValidator assertStatusCode(int expected) {
        if (response.getStatusCode() != expected) {
            throw new AssertionError(
                    "Expected status %d but got %d. Body: %s"
                            .formatted(expected, response.getStatusCode(), response.getBody()));
        }
        return this;
    }

    // ─── Internals ────────────────────────────────────────────────────────────

    private void record(String check) {
        validationLog.add(check);
        log.debug("  ✓ Queued assertion: {}", check);
    }
}
