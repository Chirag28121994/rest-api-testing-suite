package com.api.framework.client;

import com.api.framework.constants.FrameworkConstants;
import com.api.framework.model.ApiRequest;
import com.api.framework.model.ApiResponse;
import lombok.Builder;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * Decorator over {@link ApiClient} that retries failed requests with
 * exponential back-off.
 *
 * <p>A request is retried when the HTTP status code is in
 * {@code retryableStatusCodes} OR an {@link Exception} is thrown.
 *
 * <pre>{@code
 * RetryableApiClient client = RetryableApiClient.builder()
 *         .maxAttempts(3)
 *         .retryableStatusCodes(Set.of(429, 502, 503, 504))
 *         .build();
 * ApiResponse resp = client.get(request);
 * }</pre>
 */
@Slf4j
public final class RetryableApiClient extends ApiClient {

    private final int     maxAttempts;
    private final long    initialDelayMs;
    private final long    maxDelayMs;
    private final double  multiplier;
    private final Set<Integer> retryableStatusCodes;

    @Builder
    private RetryableApiClient(int maxAttempts,
                                long initialDelayMs,
                                long maxDelayMs,
                                double multiplier,
                                Set<Integer> retryableStatusCodes) {
        this.maxAttempts          = maxAttempts <= 0 ? FrameworkConstants.DEFAULT_RETRY_COUNT : maxAttempts;
        this.initialDelayMs       = initialDelayMs <= 0 ? FrameworkConstants.DEFAULT_RETRY_DELAY_MS : initialDelayMs;
        this.maxDelayMs           = maxDelayMs <= 0 ? FrameworkConstants.DEFAULT_RETRY_MAX_DELAY_MS : maxDelayMs;
        this.multiplier           = multiplier <= 0 ? 2.0 : multiplier;
        this.retryableStatusCodes = retryableStatusCodes == null
                ? Set.of(429, 500, 502, 503, 504) : retryableStatusCodes;
    }

    /** Default client with 3 attempts, 1 s initial delay. */
    public static RetryableApiClient withDefaults() {
        return RetryableApiClient.builder().build();
    }

    @NotNull
    @Override
    protected ApiResponse execute(String method, ApiRequest request) {
        long delay = initialDelayMs;
        Exception lastException = null;
        ApiResponse lastResponse = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                ApiResponse response = super.execute(method, request);
                if (!retryableStatusCodes.contains(response.getStatusCode())) {
                    return response;
                }
                lastResponse = response;
                log.warn("Attempt {}/{} got retryable status {}. Retrying in {} ms...",
                        attempt, maxAttempts, response.getStatusCode(), delay);
            } catch (Exception ex) {
                lastException = ex;
                log.warn("Attempt {}/{} threw exception: {}. Retrying in {} ms...",
                        attempt, maxAttempts, ex.getMessage(), delay);
            }

            if (attempt < maxAttempts) {
                sleep(delay);
                delay = Math.min((long)(delay * multiplier), maxDelayMs);
            }
        }

        if (lastResponse != null) return lastResponse;
        throw new RetryExhaustedException(
                "All %d attempts failed for %s %s".formatted(
                        maxAttempts, method, request.getEndpoint()),
                lastException);
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); }
        catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
    }

    // ─── Exception ───────────────────────────────────────────────────────────

    public static final class RetryExhaustedException extends RuntimeException {
        public RetryExhaustedException(String msg, Throwable cause) { super(msg, cause); }
    }
}
