package com.api.framework.retry;

import com.api.framework.constants.FrameworkConstants;
import lombok.extern.slf4j.Slf4j;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

/**
 * TestNG retry analyzer. Retries failed tests up to
 * {@link FrameworkConstants#DEFAULT_RETRY_COUNT} times.
 *
 * <p>Attach via annotation: {@code @Test(retryAnalyzer = RetryAnalyzer.class)}
 * or globally via the {@link com.api.framework.listener.RetryTransformer}.
 */
@Slf4j
public class RetryAnalyzer implements IRetryAnalyzer {

    private int attempt = 0;
    private final int maxRetries = Integer.getInteger(
            "test.retry.count", FrameworkConstants.DEFAULT_RETRY_COUNT);

    @Override
    public boolean retry(ITestResult result) {
        if (attempt < maxRetries) {
            attempt++;
            log.warn("Retrying test '{}' – attempt {}/{}",
                    result.getMethod().getMethodName(), attempt, maxRetries);
            return true;
        }
        return false;
    }
}
