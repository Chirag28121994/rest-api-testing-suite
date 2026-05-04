package com.api.framework.utils;

import com.api.framework.enums.*;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.DataProvider;

import java.util.ArrayList;
import java.util.List;

/**
 * TestNG {@link DataProvider} factory producing multi-dimensional parameter sets.
 *
 * <p>Each row in the returned array is:
 * {@code [Environment, Region, Domain, Language, UserType, AuthType]}
 *
 * <p>Usage in a test class:
 * <pre>{@code
 * @Test(dataProvider = "smokeMatrix",
 *       dataProviderClass = MultiDimensionalDataProvider.class)
 * public void testUserCreation(Environment env, Region region, Domain domain,
 *                              Language lang, UserType user, AuthType auth) { ... }
 * }</pre>
 */
public final class MultiDimensionalDataProvider {

    private MultiDimensionalDataProvider() {}

    // ─── Smoke: one representative slice ─────────────────────────────────────

    @NotNull
    @Contract(value = " -> new", pure = true)
    @DataProvider(name = "smokeMatrix", parallel = true)
    public static Object[][] smokeMatrix() {
        return new Object[][] {
            { Environment.DEV,     Region.US,   Domain.USER_MANAGEMENT, Language.ENGLISH,  UserType.STANDARD, AuthType.BEARER_JWT },
            { Environment.DEV,     Region.EU,   Domain.USER_MANAGEMENT, Language.FRENCH,   UserType.ADMIN,    AuthType.OAUTH2_CLIENT_CREDENTIALS },
            { Environment.STAGING, Region.APAC, Domain.USER_MANAGEMENT, Language.JAPANESE, UserType.PREMIUM,  AuthType.API_KEY_HEADER },
        };
    }

    // ─── Cross-region: all regions × one env ─────────────────────────────────

    @DataProvider(name = "allRegions", parallel = true)
    public static Object[][] allRegions() {
        List<Object[]> rows = new ArrayList<>();
        for (Region region : Region.values()) {
            rows.add(new Object[] {
                Environment.DEV, region, Domain.USER_MANAGEMENT,
                Language.ENGLISH, UserType.STANDARD, AuthType.BEARER_JWT
            });
        }
        return rows.toArray(Object[][]::new);
    }

    // ─── Multi-auth: all auth types ──────────────────────────────────────────

    @NotNull
    @Contract(value = " -> new", pure = true)
    @DataProvider(name = "allAuthTypes", parallel = true)
    public static Object[][] allAuthTypes() {
        return new Object[][] {
            { AuthType.BEARER_JWT,                UserType.STANDARD },
            { AuthType.OAUTH2_CLIENT_CREDENTIALS, UserType.INTERNAL_SERVICE },
            { AuthType.API_KEY_HEADER,            UserType.B2B_PARTNER },
            { AuthType.BASIC,                     UserType.ADMIN },
            { AuthType.HMAC,                      UserType.INTERNAL_SERVICE },
            { AuthType.NO_AUTH,                   UserType.GUEST },
        };
    }

    // ─── Multi-language: all languages × one env/region ──────────────────────

    @DataProvider(name = "allLanguages", parallel = true)
    public static Object[][] allLanguages() {
        List<Object[]> rows = new ArrayList<>();
        for (Language lang : Language.values()) {
            rows.add(new Object[] { lang });
        }
        return rows.toArray(Object[][]::new);
    }

    // ─── Multi-user: all user types ──────────────────────────────────────────

    @DataProvider(name = "allUserTypes", parallel = true)
    public static Object[][] allUserTypes() {
        List<Object[]> rows = new ArrayList<>();
        for (UserType u : UserType.values()) {
            rows.add(new Object[] { u });
        }
        return rows.toArray(Object[][]::new);
    }

    // ─── Full regression matrix (env × region) ────────────────────────────────

    @NotNull
    @Contract(value = " -> new", pure = true)
    @DataProvider(name = "regressionMatrix", parallel = true)
    public static Object[][] regressionMatrix() {
        return new Object[][] {
            { Environment.DEV,     Region.US,    Domain.USER_MANAGEMENT,  Language.ENGLISH,   UserType.STANDARD,         AuthType.BEARER_JWT },
            { Environment.DEV,     Region.EU,    Domain.USER_MANAGEMENT,  Language.GERMAN,    UserType.ADMIN,            AuthType.BASIC },
            { Environment.DEV,     Region.APAC,  Domain.PRODUCT_CATALOG,  Language.JAPANESE,  UserType.PREMIUM,          AuthType.OAUTH2_CLIENT_CREDENTIALS },
            { Environment.STAGING, Region.US,    Domain.ORDER_MANAGEMENT, Language.ENGLISH,   UserType.B2B_PARTNER,      AuthType.API_KEY_HEADER },
            { Environment.STAGING, Region.EU,    Domain.PRODUCT_CATALOG,  Language.FRENCH,    UserType.STANDARD,         AuthType.BEARER_JWT },
            { Environment.STAGING, Region.LATAM, Domain.ORDER_MANAGEMENT, Language.PORTUGUESE,UserType.STANDARD,         AuthType.OAUTH2_AUTH_CODE },
            { Environment.UAT,     Region.US,    Domain.PAYMENT,          Language.ENGLISH,   UserType.INTERNAL_SERVICE, AuthType.HMAC },
            { Environment.UAT,     Region.MEA,   Domain.USER_MANAGEMENT,  Language.ARABIC,    UserType.READ_ONLY,        AuthType.API_KEY_QUERY },
        };
    }
}
