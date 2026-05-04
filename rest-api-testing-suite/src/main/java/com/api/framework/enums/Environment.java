package com.api.framework.enums;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

/**
 * Supported deployment environments.
 */
@Getter
public enum Environment {
    DEV("dev"),
    QA("qa"),
    STAGING("staging"),
    UAT("uat"),
    PROD("prod");

    private final String value;

    Environment(String value) { this.value = value; }

    @NotNull
    public static Environment fromString(String value) {
        for (Environment env : values()) {
            if (env.value.equalsIgnoreCase(value)) return env;
        }
        return DEV;
        //throw new IllegalArgumentException("Unknown environment: " + value);
    }
}
