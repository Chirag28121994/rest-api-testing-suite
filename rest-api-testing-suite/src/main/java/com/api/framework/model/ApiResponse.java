package com.api.framework.model;

import io.restassured.response.Response;
import lombok.Builder;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Wraps a REST Assured {@link Response} with additional metadata
 * (timing, correlation id, context snapshot) for richer assertions and reporting.
 */
@Getter
@Builder
public final class ApiResponse {

    private final Response          rawResponse;
    private final int               statusCode;
    private final String            body;
    private final Map<String,String> headers;
    private final Duration          responseTime;
    private final Instant           timestamp;
    private final String            correlationId;
    private final String            requestUrl;
    private final String            httpMethod;

    // ─── Factory ─────────────────────────────────────────────────────────────

    public static ApiResponse of(@NotNull Response raw, String method,
                                 String url, String correlationId,
                                 Instant start) {
        Map<String,String> hdrs = raw.getHeaders().asList().stream()
                .collect(java.util.stream.Collectors.toMap(
                        io.restassured.http.Header::getName,
                        io.restassured.http.Header::getValue,
                        (a, b) -> a));

        return ApiResponse.builder()
                .rawResponse(raw)
                .statusCode(raw.getStatusCode())
                .body(raw.getBody().asString())
                .headers(hdrs)
                .responseTime(Duration.between(start, Instant.now()))
                .timestamp(Instant.now())
                .correlationId(correlationId)
                .requestUrl(url)
                .httpMethod(method)
                .build();
    }

    // ─── Convenience ─────────────────────────────────────────────────────────

    public boolean isSuccess() { return statusCode >= 200 && statusCode < 300; }

    public <T> T as(Class<T> clazz) { return rawResponse.as(clazz); }

    public io.restassured.path.json.JsonPath jsonPath() { return rawResponse.jsonPath(); }

    public String header(String name) { return headers.get(name); }

    public long responseTimeMs() { return responseTime.toMillis(); }

    @NotNull
    @Override
    public String toString() {
        return "[%s %s] → %d (%dms)".formatted(
                httpMethod, requestUrl, statusCode, responseTimeMs());
    }
}
