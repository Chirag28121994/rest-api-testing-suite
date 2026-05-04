package com.api.framework.retry;

import org.jetbrains.annotations.NotNull;
import org.testng.IAnnotationTransformer;
import org.testng.annotations.ITestAnnotation;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Globally attaches {@link RetryAnalyzer} to every {@code @Test} method
 * so no test class needs to declare {@code retryAnalyzer} explicitly.
 *
 * <p>Register in {@code testng.xml}:
 * <pre>{@code
 * <listeners>
 *   <listener class-name="com.api.framework.retry.RetryTransformer"/>
 * </listeners>
 * }</pre>
 */
public class RetryTransformer implements IAnnotationTransformer {

    @Override
    public void transform(@NotNull ITestAnnotation annotation,
                          Class testClass,
                          Constructor testConstructor,
                          Method testMethod) {
        annotation.setRetryAnalyzer(RetryAnalyzer.class);
    }
}
