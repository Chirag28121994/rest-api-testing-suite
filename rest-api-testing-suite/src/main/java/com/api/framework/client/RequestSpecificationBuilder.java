package com.api.framework.client;

import com.api.framework.auth.AuthStrategyFactory;
import com.api.framework.config.EnvironmentConfig;
import com.api.framework.config.TestContext;
import com.api.framework.constants.FrameworkConstants;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;

/**
 * Fluent builder that produces a fully-configured {@link RequestSpecification}
 * from the active {@link TestContext}.
 *
 * <p>Usage:
 * <pre>{@code
 * RequestSpecification spec = RequestSpecificationBuilder.fromContext()
 *     .withAdditionalHeader("X-Custom", "value")
 *     .build();
 * }</pre>
 */
@Slf4j
public final class RequestSpecificationBuilder {

    private final RequestSpecBuilder builder;
    private final TestContext ctx;

    private RequestSpecificationBuilder() {
        this.ctx     = TestContext.get();
        this.builder = new RequestSpecBuilder();
        applyDefaults();
    }

    // ─── Factory ─────────────────────────────────────────────────────────────

    @NotNull
    @Contract(" -> new")
    public static RequestSpecificationBuilder fromContext() {
        return new RequestSpecificationBuilder();
    }

    // ─── Fluent customisation ─────────────────────────────────────────────────

    public RequestSpecificationBuilder withAdditionalHeader(String name, String value) {
        builder.addHeader(name, value);
        return this;
    }

    public RequestSpecificationBuilder withAdditionalHeaders(Map<String, String> headers) {
        builder.addHeaders(headers);
        return this;
    }

    public RequestSpecificationBuilder withQueryParam(String name, Object value) {
        builder.addQueryParam(name, value);
        return this;
    }

    public RequestSpecificationBuilder withContentType(ContentType contentType) {
        builder.setContentType(contentType);
        return this;
    }

    public RequestSpecificationBuilder withBody(Object body) {
        builder.setBody(body);
        return this;
    }

    public RequestSpecificationBuilder withLogging(LogDetail logDetail) {
        builder.log(logDetail);
        return this;
    }

    // ─── Build ────────────────────────────────────────────────────────────────

    /**
     * Produces the fully-configured spec. Auth is applied here so that
     * token-refresh side-effects occur inside the test thread.
     */
    public RequestSpecification build() {
        RequestSpecification spec = given().spec(builder.build());
        AuthStrategyFactory.get(ctx.getAuthType()).apply(spec);
        return spec;
    }

    // ─── Internals ───────────────────────────────────────────────────────────

    private void applyDefaults() {
        String baseUrl = EnvironmentConfig.getBaseUrl(
                ctx.getEnvironment(), ctx.getRegion(), ctx.getDomain());

        int connTimeout = EnvironmentConfig.getConnectionTimeout(
                ctx.getEnvironment(), ctx.getRegion());
        int readTimeout = EnvironmentConfig.getReadTimeout(
                ctx.getEnvironment(), ctx.getRegion());

        builder.setBaseUri(baseUrl)
               .setContentType(ContentType.JSON)
               .setAccept(ContentType.JSON)
               .addHeader(FrameworkConstants.ACCEPT_LANGUAGE,
                       ctx.getLanguage().getAcceptLanguageHeader())
               .addHeader(FrameworkConstants.X_REGION,
                       ctx.getRegion().getCode())
               .addHeader(FrameworkConstants.X_USER_TYPE,
                       ctx.getUserType().getRole())
               .addHeader(FrameworkConstants.X_REQUEST_ID,
                       UUID.randomUUID().toString())
               .addHeader(FrameworkConstants.X_CORRELATION_ID,
                       ctx.getCorrelationId())
               .addFilter(new AllureRestAssured())
               .log(LogDetail.ALL)
               .setConfig(io.restassured.config.RestAssuredConfig.config()
                       .httpClient(io.restassured.config.HttpClientConfig.httpClientConfig()
                               .setParam("http.connection.timeout", connTimeout)
                               .setParam("http.socket.timeout",     readTimeout)));

        log.debug("Built spec for env={} region={} domain={} lang={} user={} auth={}",
                ctx.getEnvironment(), ctx.getRegion(), ctx.getDomain(),
                ctx.getLanguage(), ctx.getUserType(), ctx.getAuthType());
    }
}
