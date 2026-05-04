package com.api.framework.constants;

/** Central place for all framework-level constants. */
public final class FrameworkConstants {

    private FrameworkConstants() {}

    // ─── Config keys ──────────────────────────────────────────────────────────
    public static final String ENV_KEY              = "env";
    public static final String REGION_KEY           = "region";
    public static final String DOMAIN_KEY           = "domain";
    public static final String LANGUAGE_KEY         = "language";
    public static final String USER_TYPE_KEY        = "userType";
    public static final String AUTH_TYPE_KEY        = "authType";

    // ─── HTTP headers ─────────────────────────────────────────────────────────
    public static final String CONTENT_TYPE         = "Content-Type";
    public static final String ACCEPT               = "Accept";
    public static final String AUTHORIZATION        = "Authorization";
    public static final String X_API_KEY            = "X-API-Key";
    public static final String X_REQUEST_ID         = "X-Request-Id";
    public static final String X_CORRELATION_ID     = "X-Correlation-Id";
    public static final String X_REGION             = "X-Region";
    public static final String ACCEPT_LANGUAGE      = "Accept-Language";
    public static final String X_USER_TYPE          = "X-User-Type";
    public static final String BEARER_PREFIX        = "Bearer ";
    public static final String BASIC_PREFIX         = "Basic ";

    // ─── Media types ──────────────────────────────────────────────────────────
    public static final String APPLICATION_JSON     = "application/json";
    public static final String APPLICATION_XML      = "application/xml";
    public static final String APPLICATION_FORM     = "application/x-www-form-urlencoded";

    // ─── Retry ────────────────────────────────────────────────────────────────
    public static final int    DEFAULT_RETRY_COUNT         = 3;
    public static final long   DEFAULT_RETRY_DELAY_MS      = 1000L;
    public static final long   DEFAULT_RETRY_MAX_DELAY_MS  = 5000L;

    // ─── Timeouts ─────────────────────────────────────────────────────────────
    public static final int    CONNECTION_TIMEOUT_MS = 10_000;
    public static final int    READ_TIMEOUT_MS       = 30_000;
    public static final int    TOKEN_EXPIRY_BUFFER_S = 60;

    // ─── Report ───────────────────────────────────────────────────────────────
    public static final String REPORTS_DIR          = "test-output/reports";
    public static final String ALLURE_RESULTS_DIR   = "target/allure-results";
    public static final String EXTENT_REPORT_FILE   = REPORTS_DIR + "/ExtentReport.html";

    // ─── Test data ────────────────────────────────────────────────────────────
    public static final String TEST_DATA_DIR        = "src/test/resources/testdata";
    public static final String CONFIG_DIR           = "src/test/resources/config";

    // ─── Virtual threads ──────────────────────────────────────────────────────
    public static final String VIRTUAL_THREAD_PREFIX = "vt-api-test-";
}
