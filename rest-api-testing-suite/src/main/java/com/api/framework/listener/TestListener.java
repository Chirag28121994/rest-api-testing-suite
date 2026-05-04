package com.api.framework.listener;

import com.api.framework.config.TestContext;
import com.api.framework.report.AllureManager;
import com.api.framework.report.ExtentReportManager;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.testng.*;

/**
 * Composite TestNG listener that:
 * <ul>
 *   <li>Creates/closes Extent test nodes around each test method</li>
 *   <li>Attaches Allure context labels</li>
 *   <li>Logs test lifecycle events</li>
 *   <li>Flushes the report on suite completion</li>
 * </ul>
 */
@Slf4j
public class TestListener implements ITestListener, ISuiteListener {

    // ─── Suite ────────────────────────────────────────────────────────────────

    @Override
    public void onStart(@NotNull ISuite suite) {
        log.info("╔══════════════════════════════════════════════╗");
        log.info("║  Suite Started: {}  ║", pad(suite.getName(), 32));
        log.info("╚══════════════════════════════════════════════╝");
    }

    @Override
    public void onFinish(@NotNull ISuite suite) {
        ExtentReportManager.flush();
        log.info("╔══════════════════════════════════════════════╗");
        log.info("║  Suite Finished: {}  ║", pad(suite.getName(), 31));
        log.info("╚══════════════════════════════════════════════╝");
    }

    // ─── Test ────────────────────────────────────────────────────────────────

    @Override
    public void onTestStart(@NotNull ITestResult result) {
        String name = result.getMethod().getMethodName();
        String desc = result.getMethod().getDescription();
        log.info("▶ START  {}", name);

        ExtentReportManager.createTest(name,
                desc != null ? desc : "No description");
        AllureManager.attachContextLabels();
    }

    @Override
    public void onTestSuccess(@NotNull ITestResult result) {
        log.info("✅ PASS   {}", result.getMethod().getMethodName());
        ExtentReportManager.pass("Test passed");
      //  ExtentReportManager.removeTest();
       // TestContext.clear();
    }

    @Override
    public void onTestFailure(@NotNull ITestResult result) {
        log.error("❌ FAIL   {}", result.getMethod().getMethodName());
        log.error("   Cause: {}", result.getThrowable().getMessage());

        ExtentReportManager.fail(result.getThrowable().getMessage());
        AllureManager.attachText("Failure", result.getThrowable().toString());
      //  ExtentReportManager.removeTest();
       // TestContext.clear();
    }

    @Override
    public void onTestSkipped(@NotNull ITestResult result) {
        log.warn("⏭ SKIP   {}", result.getMethod().getMethodName());
        ExtentReportManager.skip("Test skipped");
      //  ExtentReportManager.removeTest();
       // TestContext.clear();
    }

    @Override
    public void onTestFailedButWithinSuccessPercentage(@NotNull ITestResult result) {
        log.warn("⚠ PARTIAL {}", result.getMethod().getMethodName());
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    @NotNull
    private String pad(@NotNull String s, int width) {
        return s.length() >= width ? s.substring(0, width)
                : s + " ".repeat(width - s.length());
    }
}
