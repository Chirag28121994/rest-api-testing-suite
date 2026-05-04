package com.api.tests;

import com.api.framework.client.ApiClient;
import com.api.framework.client.RetryableApiClient;
import com.api.framework.client.VirtualThreadApiClient;
import com.api.framework.config.TestContext;
import com.api.framework.enums.*;
import com.api.framework.report.AllureManager;
import com.api.framework.report.ExtentReportManager;
import io.qameta.allure.Step;
import lombok.extern.slf4j.Slf4j;
import org.testng.ITestContext;
import org.testng.Reporter;
import org.testng.annotations.*;

/**
 * Root base class for all API tests.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Initialise {@link TestContext} from suite params or data-provider args</li>
 *   <li>Expose typed client instances to subclasses</li>
 *   <li>Manage Allure labels</li>
 *   <li>Clean up ThreadLocal state after each test</li>
 * </ul>
 *
 * <h3>Context initialisation priority</h3>
 * <ol>
 *   <li>Data-provider parameters (highest priority)</li>
 *   <li>TestNG suite / test XML {@code <parameter>} elements</li>
 *   <li>JVM system properties ({@code -Denv=staging …})</li>
 *   <li>Built-in defaults (lowest priority)</li>
 * </ol>
 */
@Slf4j
@Listeners(com.api.framework.listener.TestListener.class)
public abstract class BaseTest {

    // ─── Clients (protected so subclasses use them directly) ──────────────────

    protected final ApiClient              apiClient       = ApiClient.getInstance();
    protected final RetryableApiClient     retryClient     = RetryableApiClient.withDefaults();
    protected final VirtualThreadApiClient vtClient        = VirtualThreadApiClient.getInstance();
    public TestContext context;
    protected static ThreadLocal<TestContext> testContext = new ThreadLocal<>();

    // ─── Suite lifecycle ─────────────────────────────────────────────────────

    @BeforeSuite(alwaysRun = true)
    public void beforeSuite() {
        String suiteName = Reporter.getCurrentTestResult().getTestContext().getSuite().getName();
        log.info("=== Suite starting: {} ===", suiteName);
        ExtentReportManager.getExtent(); // eager init
    }

    @BeforeMethod(alwaysRun = true)
    public void setUpContext(Method method) {
        TestContext context = new TestContext();
        // Initialize your drivers/clients here
        testContext.set(context);
    }

    @AfterSuite(alwaysRun = true)
    public void afterSuite() {
        ExtentReportManager.flush();
        log.info("=== Suite finished ===");
    }

    // ─── Per-test context init (no data provider) ─────────────────────────────

    @BeforeMethod(alwaysRun = true)
    public void initContextFromSuiteParams(ITestContext ctx) {
        // Only initialise if a data-provider @BeforeMethod hasn't already done so
        //if (!isContextInitialised()) {
            TestContext.set(buildContextFromSuiteParams(ctx));
        //}
        AllureManager.attachContextLabels();
        log.debug("Context ready: {}", TestContext.get());
    }


    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        TestContext.clear();
        ExtentReportManager.removeTest();
    }

    // ─── Data-provider helper (call from @BeforeMethod or test method) ─────────

    /**
     * Initialise TestContext from a full data-provider row
     * ({@link com.api.framework.utils.MultiDimensionalDataProvider#regressionMatrix}).
     */
    @Step("Initialise TestContext: env={0} region={1} domain={2} lang={3} user={4} auth={5}")
    protected void initContext(Environment env, Region region, Domain domain,
                                Language lang, UserType userType, AuthType authType) {
        TestContext.set(TestContext.builder()
                .environment(env)
                .region(region)
                .domain(domain)
                .language(lang)
                .userType(userType)
                .authType(authType)
                .build());
        log.info("Context: {}", TestContext.get());
    }

    /** Convenience when only auth/user vary. */
    protected void initContext(AuthType authType, UserType userType) {
        TestContext existing = TestContext.get();
        TestContext.set(TestContext.builder()
                .environment(existing.getEnvironment())
                .region(existing.getRegion())
                .domain(existing.getDomain())
                .language(existing.getLanguage())
                .userType(userType)
                .authType(authType)
                .build());
    }

    /** Convenience when only language varies. */
    protected void initContext(Language lang) {
        TestContext existing = TestContext.get();
        TestContext.set(TestContext.builder()
                .environment(existing.getEnvironment())
                .region(existing.getRegion())
                .domain(existing.getDomain())
                .language(lang)
                .userType(existing.getUserType())
                .authType(existing.getAuthType())
                .build());
    }

    // ─── Internals ────────────────────────────────────────────────────────────

    private boolean isContextInitialised() {
        try { TestContext.get(); return true; }
        catch (IllegalStateException e) { return false; }
    }

    private TestContext buildContextFromSuiteParams(ITestContext ctx) {
        String env      = param(ctx, "env",      "dev");
        String region   = param(ctx, "region",   "us");
        String domain   = param(ctx, "domain",   "user-management");
        String lang     = param(ctx, "language", "en");
        String userType = param(ctx, "userType", "standard");
        String authType = param(ctx, "authType", "bearer_jwt");

        return TestContext.builder()
                .environment(Environment.fromString(env))
                .region(Region.fromString(region))
                .domain(Domain.fromString(domain))
                .language(Language.fromString(lang))
                .userType(UserType.fromString(userType))
                .authType(AuthType.fromString(authType))
                .build();
    }

    private String param(ITestContext ctx, String name, String defaultValue) {
        String val = ctx.getCurrentXmlTest().getParameter(name);
        if (val == null) val = System.getProperty(name);
        return val != null ? val : defaultValue;
    }
}
