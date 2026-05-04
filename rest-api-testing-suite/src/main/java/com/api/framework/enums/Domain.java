package com.api.framework.enums;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

/** Business domain / service vertical. */
@Getter
public enum Domain {
    USER_MANAGEMENT("user-management"),
    PRODUCT_CATALOG("product-catalog"),
    ORDER_MANAGEMENT("order-management"),
    PAYMENT("payment"),
    NOTIFICATION("notification"),
    INVENTORY("inventory"),
    ANALYTICS("analytics");

    private final String value;

    Domain(String value) { this.value = value; }

    @NotNull
    public static Domain fromString(String value) {
        for (Domain d : values()) {
            if (d.value.equalsIgnoreCase(value)) return d;
        }

        return USER_MANAGEMENT;
        //throw new IllegalArgumentException("Unknown domain: " + value);
    }
}
