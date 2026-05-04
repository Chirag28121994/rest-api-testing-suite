package com.api.framework.client;

import com.api.framework.config.TestContext;
import com.api.framework.constants.FrameworkConstants;
import com.api.framework.model.ApiRequest;
import com.api.framework.model.ApiResponse;
import io.qameta.allure.Allure;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.stream.Collectors;

/**
 * Executes multiple API requests concurrently using <b>Java 21 Virtual Threads</b>.
 *
 * <p>Virtual threads eliminate platform-thread overhead for I/O-bound HTTP calls,
 * enabling thousands of concurrent requests with minimal memory footprint.
 *
 * <p>Each virtual thread receives its own copy of the {@link TestContext}
 * so auth, language and region settings are correctly propagated.
 *
 * <pre>{@code
 * var client = VirtualThreadApiClient.getInstance();
 *
 * List<ApiRequest> requests = List.of(req1, req2, req3);
 * List<ApiResponse> responses = client.executeParallel(requests);
 * }</pre>
 */
@Slf4j
public final class VirtualThreadApiClient {

    private static final VirtualThreadApiClient INSTANCE = new VirtualThreadApiClient();

    private VirtualThreadApiClient() {}

    public static VirtualThreadApiClient getInstance() { return INSTANCE; }

    // ─── Parallel execution ───────────────────────────────────────────────────

    /**
     * Execute a list of requests in parallel on virtual threads.
     * Results are returned in the same order as the input list.
     *
     * @param requests list of requests to execute
     * @return ordered list of responses
     */
    @NotNull
    public List<ApiResponse> executeParallel(List<ApiRequest> requests) {
        return executeParallel(requests, ApiClient.getInstance());
    }

    /**
     * Execute in parallel using a specific client (e.g. {@link RetryableApiClient}).
     */
    @NotNull
    public List<ApiResponse> executeParallel(List<ApiRequest> requests, ApiClient client) {
        TestContext parentCtx = TestContext.get();
        // Capture the Allure UUID from the main TestNG thread
        String allureUuid = Allure.getLifecycle().getCurrentTestCase().orElse(null);

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<ApiResponse>> futures = new ArrayList<>(requests.size());

            for (ApiRequest request : requests) {
                futures.add(executor.submit(() -> {
                    // 1. Immediate Context Injection
                    TestContext.set(parentCtx);
                    if (allureUuid != null) {
                        Allure.getLifecycle().setCurrentTestCase(allureUuid);
                    }

                    try {
                        // 2. Perform the I/O call
                        return client.get(request);
                    } finally {
                        // 3. Only clear your custom context
                        TestContext.clear();
                    }
                }));
            }
            return collectResults(futures);
        }
    }

    /**
     * Execute a map of named requests in parallel.
     *
     * @param namedRequests map of label → request
     * @return map of label → response (preserves keys)
     */
    public Map<String, ApiResponse> executeParallelNamed(@NotNull Map<String, ApiRequest> namedRequests) {
        TestContext parentCtx = TestContext.get();

        // 1. Capture the Allure Test UUID before leaving the main TestNG thread
        String allureUuid = io.qameta.allure.Allure.getLifecycle().getCurrentTestCase().orElse(null);

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Map<String, Future<ApiResponse>> futures = new ConcurrentHashMap<>();

            namedRequests.forEach((name, request) ->
                    futures.put(name, executor.submit(() -> {
                        // 2. Propagate your custom TestContext
                        TestContext.set(parentCtx);

                        // 3. Propagate the Allure Context
                        if (allureUuid != null) {
                            io.qameta.allure.Allure.getLifecycle().setCurrentTestCase(allureUuid);
                        }

                        try {
                            return ApiClient.getInstance().get(request);
                        } finally {
                            TestContext.clear();
                        }
                    }))
            );

            return futures.entrySet().stream().collect(Collectors.toMap(
                    Map.Entry::getKey,
                    e -> {
                        try { return e.getValue().get(); }
                        catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            throw new VirtualThreadExecutionException(
                                    "Interrupted waiting for " + e.getKey(), ie);
                        }
                        catch (ExecutionException ex) {
                            throw new VirtualThreadExecutionException(
                                    "Execution failed for " + e.getKey(), ex.getCause());
                        }
                    }
            ));
        }
    }

    /**
     * Fire-and-forget: submit requests; return immediately.
     * Useful for load/stress scenarios where results are collected later.
     */
    public List<Future<ApiResponse>> submitAll(List<ApiRequest> requests,
                                                ExecutorService executor) {
        TestContext parentCtx = TestContext.get();
        List<Future<ApiResponse>> futures = new ArrayList<>();
        ApiClient client = ApiClient.getInstance();

        for (ApiRequest request : requests) {
            futures.add(executor.submit(() -> {
                TestContext.set(parentCtx);
                try {
                    return client.get(request);
                } finally {
                    TestContext.clear();
                }
            }));
        }
        return futures;
    }

    /**
     * Create a virtual-thread executor with a named thread factory.
     * Callers are responsible for shutting it down.
     */
    public static ExecutorService newVirtualThreadExecutor() {
        return Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual()
                      .name(FrameworkConstants.VIRTUAL_THREAD_PREFIX, 0)
                      .factory());
    }

    // ─── Internals ────────────────────────────────────────────────────────────

    private List<ApiResponse> collectResults(List<Future<ApiResponse>> futures) {
        List<ApiResponse> results = new ArrayList<>(futures.size());
        for (Future<ApiResponse> future : futures) {
            try {
                results.add(future.get());
            } catch (ExecutionException ex) {
                // Unwrapping the exception so the log shows the real cause (e.g., UnknownHostException)
                Throwable cause = ex.getCause();
                // ATTACH TO ALLURE HERE (On the stable Main Thread)
                // This ensures that even if the virtual thread context vanished,
                // the main thread records the specific network failure.
                Allure.addAttachment("Virtual Thread Failure Detail",
                        "Host: " + cause.getMessage());
                log.error("Virtual thread task failed: {}", cause.getMessage());
                throw new VirtualThreadExecutionException(cause.getMessage(), cause);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new VirtualThreadExecutionException("Interrupted", ie);
            }
        }
        return results;
    }

    // ─── Exception ───────────────────────────────────────────────────────────

    public static final class VirtualThreadExecutionException extends RuntimeException {
        public VirtualThreadExecutionException(String msg, Throwable cause) {
            super(msg, cause);
        }
    }
}
