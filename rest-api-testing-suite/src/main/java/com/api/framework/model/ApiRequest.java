package com.api.framework.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Singular;

import java.util.Map;

/**
 * Immutable value object representing a complete API request.
 * Built by test code and consumed by {@link com.api.framework.client.ApiClient}.
 */
@Getter
@Builder
public final class ApiRequest {

    private final String endpoint;

    @Builder.Default
    private final String method = "GET";

    private final Object body;

    @Singular
    private final Map<String, String> headers;

    @Singular("queryParam")
    private final Map<String, Object> queryParams;

    @Singular("pathParam")
    private final Map<String, Object> pathParams;

    /** Override content-type; defaults to application/json */
    private final String contentType;

    /** Max response-time SLA in milliseconds; 0 = no SLA check */
    @Builder.Default
    private final long slaMs = 0;
}
