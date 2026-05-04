package com.api.framework.utils;

import com.api.framework.config.TestContext;
import com.api.framework.enums.Language;
import com.github.javafaker.Faker;
import lombok.extern.slf4j.Slf4j;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Locale-aware random test-data generator backed by Java Faker.
 *
 * <p>One Faker instance per locale is cached so construction cost is paid once.
 */
@Slf4j
public final class FakerUtils {

    private static final Map<Locale, Faker> CACHE = new ConcurrentHashMap<>();

    private FakerUtils() {}

    // ─── Faker access ─────────────────────────────────────────────────────────

    public static Faker faker() {
        try {
            Language lang = TestContext.get().getLanguage();
            return CACHE.computeIfAbsent(
                    Locale.forLanguageTag(lang.getLocale()), Faker::new);
        } catch (Exception e) {
            return CACHE.computeIfAbsent(Locale.ENGLISH, Faker::new);
        }
    }

    // ─── Convenience generators ───────────────────────────────────────────────

    public static String firstName()     { return faker().name().firstName(); }
    public static String lastName()      { return faker().name().lastName(); }
    public static String fullName()      { return faker().name().fullName(); }
    public static String email()         { return faker().internet().emailAddress(); }
    public static String phone()         { return faker().phoneNumber().phoneNumber(); }
    public static String username()      { return faker().name().username(); }
    public static String password()      { return faker().internet().password(8, 20, true, true, true); }
    public static String uuid()          { return java.util.UUID.randomUUID().toString(); }
    public static String streetAddress() { return faker().address().streetAddress(); }
    public static String city()          { return faker().address().city(); }
    public static String country()       { return faker().address().country(); }
    public static String zipCode()       { return faker().address().zipCode(); }
    public static String companyName()   { return faker().company().name(); }
    public static String productName()   { return faker().commerce().productName(); }
    public static String price()         { return faker().commerce().price(); }
    public static double priceDouble()   { return Double.parseDouble(faker().commerce().price()); }
    public static int    randomInt(int min, int max) { return faker().number().numberBetween(min, max); }
    public static String randomAlpha(int count)      { return faker().lorem().characters(count, true, false); }
    public static String sentence()      { return faker().lorem().sentence(); }

    /** Generates a valid-looking credit card number (test only). */
    public static String creditCard()    { return faker().finance().creditCard(); }
}
