package com.api.framework.enums;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

/**
 * Supported deployment regions.
 */
@Getter
public enum Region {
    US("us", "America/New_York"),
    EU("eu", "Europe/London"),
    APAC("apac", "Asia/Singapore"),
    LATAM("latam", "America/Sao_Paulo"),
    MEA("mea", "Asia/Dubai");

    private final String code;
    private final String timezone;

    Region(String code, String timezone) {
        this.code = code;
        this.timezone = timezone;
    }

    @NotNull
    public static Region fromString(String value) {
        for (Region r : values()) {
            if (r.code.equalsIgnoreCase(value)) return r;
        }
        return US;
        //throw new IllegalArgumentException("Unknown region: " + value);
    }
}
