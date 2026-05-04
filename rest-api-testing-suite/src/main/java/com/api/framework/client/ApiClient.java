package com.api.framework.client;

import com.api.framework.config.TestContext;
import com.api.framework.model.ApiRequest;
import com.api.framework.model.ApiResponse;
import io.restassured.specification.RequestSpecification;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;

/**
 * Central HTTP client.
 *
 * <p>Every method builds a fresh {@link RequestSpecification} from the active
 * {@link TestContext}, applies auth, injects tracing headers, and wraps the
 * raw REST Assured {@code Response} in an {@link ApiResponse}.
 *
 * <p>Use {@link RetryableApiClient} or {@link VirtualThreadApiClient} for
 * resilience / concurrency respectively.
 */
@Slf4j
public class ApiClient {

    // ─── Singleton per thread – thread-safety via ThreadLocal context ─────────

    private static final ApiClient INSTANCE = new ApiClient();

    protected ApiClient() {}

    public static ApiClient getInstance() { return INSTANCE; }

    // ─── HTTP verbs ───────────────────────────────────────────────────────────

    public ApiResponse get(ApiRequest request) {
        return execute("GET", request);
    }

    public ApiResponse post(ApiRequest request) {
        return execute("POST", request);
    }

    public ApiResponse put(ApiRequest request) {
        return execute("PUT", request);
    }

    public ApiResponse patch(ApiRequest request) {
        return execute("PATCH", request);
    }

    public ApiResponse delete(ApiRequest request) {
        return execute("DELETE", request);
    }

    public ApiResponse head(ApiRequest request) {
        return execute("HEAD", request);
    }

    public ApiResponse options(ApiRequest request) {
        return execute("OPTIONS", request);
    }

    // ─── Core execute ─────────────────────────────────────────────────────────

    protected ApiResponse execute(String method, ApiRequest request) {
        TestContext ctx  = TestContext.get();
        Instant     start = Instant.now();

        log.info("[{}] {} {}", ctx.getCorrelationId(), method, request.getEndpoint());

        RequestSpecification spec = buildSpec(request);

        var raw = switch (method.toUpperCase()) {
            case "GET"     -> spec.get(request.getEndpoint());
            case "POST"    -> spec.post(request.getEndpoint());
            case "PUT"     -> spec.put(request.getEndpoint());
            case "PATCH"   -> spec.patch(request.getEndpoint());
            case "DELETE"  -> spec.delete(request.getEndpoint());
            case "HEAD"    -> spec.head(request.getEndpoint());
            case "OPTIONS" -> spec.options(request.getEndpoint());
            default        -> throw new IllegalArgumentException("Unknown method: " + method);
        };

        ApiResponse response = ApiResponse.of(raw, method,
                request.getEndpoint(), ctx.getCorrelationId(), start);

        log.info("[{}] {} → {} ({}ms)", ctx.getCorrelationId(),
                method, response.getStatusCode(), response.responseTimeMs());

        return response;
    }

    // ─── Spec builder ─────────────────────────────────────────────────────────

    private RequestSpecification buildSpec(@NotNull ApiRequest request) {
        var builder = RequestSpecificationBuilder.fromContext();

        if (request.getHeaders() != null && !request.getHeaders().isEmpty()) {
            builder.withAdditionalHeaders(request.getHeaders());
        }

        if (request.getQueryParams() != null) {
            request.getQueryParams().forEach(builder::withQueryParam);
        }

        if (request.getBody() != null) {
            builder.withBody(request.getBody());
        }

        RequestSpecification spec = builder.build();

        // Path params resolved directly on the spec
        if (request.getPathParams() != null) {
            request.getPathParams().forEach(spec::pathParam);
        }

        return spec;
    }
}
