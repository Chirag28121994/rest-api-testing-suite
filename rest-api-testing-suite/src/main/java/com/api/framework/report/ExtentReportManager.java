package com.api.framework.report;

import com.api.framework.config.TestContext;
import com.api.framework.constants.FrameworkConstants;
import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Thread-safe ExtentReports manager.
 *
 * <p>One {@link ExtentReports} instance is shared per suite run.
 * Per-thread {@link ExtentTest} nodes are stored in a {@link ThreadLocal}
 * so parallel tests write to independent nodes.
 */
@Slf4j
public final class ExtentReportManager {

    private static volatile ExtentReports extent;
    private static final ThreadLocal<ExtentTest> testNode = new ThreadLocal<>();
    private static final Object LOCK = new Object();

    private ExtentReportManager() {}

    // ─── Lifecycle ────────────────────────────────────────────────────────────

    public static ExtentReports getExtent() {
        if (extent == null) {
            synchronized (LOCK) {
                if (extent == null) {
                    extent = createExtent();
                }
            }
        }
        return extent;
    }

    public static void flush() {
        if (extent != null) {
            extent.flush();
            log.info("Extent report flushed to {}", FrameworkConstants.EXTENT_REPORT_FILE);
        }
    }

    // ─── Test node ────────────────────────────────────────────────────────────

    public static ExtentTest createTest(String testName, String description) {
        ExtentTest test = getExtent().createTest(testName, description);
        testNode.set(test);
        try {
            TestContext ctx = TestContext.get();
            test.assignCategory(
                    ctx.getEnvironment().getValue(),
                    ctx.getRegion().getCode(),
                    ctx.getDomain().getValue(),
                    ctx.getUserType().getRole(),
                    ctx.getAuthType().getValue(),
                    ctx.getLanguage().getCode());
        } catch (Exception ignored) { /* context may not be set yet */ }
        return test;
    }

    @NotNull
    public static ExtentTest getTest() {
        ExtentTest test = testNode.get();
        if (test == null) throw new IllegalStateException("No ExtentTest for current thread");
        return test;
    }

    public static void removeTest() { testNode.remove(); }

    // ─── Logging helpers ─────────────────────────────────────────────────────

    public static void pass(String message) {
        getTest().pass(message);
    }

    public static void fail(String message) {
        getTest().fail(message);
    }

    public static void info(String message) {
        getTest().info(message);
    }

    public static void skip(String message) {
        getTest().skip(message);
    }

    // ─── Builder ──────────────────────────────────────────────────────────────

    private static ExtentReports createExtent() {
        new File(FrameworkConstants.REPORTS_DIR).mkdirs();

        String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String reportPath = FrameworkConstants.REPORTS_DIR
                + "/ExtentReport_" + timestamp + ".html";

        ExtentSparkReporter spark = new ExtentSparkReporter(reportPath);
        spark.config().setTheme(Theme.DARK);
        spark.config().setDocumentTitle("API Test Report");
        spark.config().setReportName("REST API Testing Suite");
        spark.config().setEncoding("UTF-8");

        ExtentReports er = new ExtentReports();
        er.attachReporter(spark);
        er.setSystemInfo("Framework",    "REST API Testing Suite v1.0");
        er.setSystemInfo("Java Version", System.getProperty("java.version"));
        er.setSystemInfo("Environment",  System.getProperty("env", "dev"));
        er.setSystemInfo("Region",       System.getProperty("region", "us"));
        er.setSystemInfo("Domain",       System.getProperty("domain", "N/A"));

        log.info("Extent report will be written to: {}", reportPath);
        return er;
    }
}
