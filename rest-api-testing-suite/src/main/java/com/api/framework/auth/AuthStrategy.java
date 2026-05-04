package com.api.framework.auth;

import io.restassured.specification.RequestSpecification;

/**
 * Strategy interface for applying authentication to a REST Assured request.
 * Each concrete strategy handles exactly one {@link com.api.framework.enums.AuthType}.
 */
public interface AuthStrategy {
    /**
     * Apply auth artefacts (headers, query params, etc.) to the given spec.
     *
     * @param spec the {@link RequestSpecification} to mutate
     */
    void apply(RequestSpecification spec);
}
