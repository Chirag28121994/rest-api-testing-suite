package com.api.framework.enums;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

/** Types of users exercising the API. */
@Getter
public enum UserType {
    ADMIN("admin"),
    STANDARD("standard"),
    GUEST("guest"),
    PREMIUM("premium"),
    INTERNAL_SERVICE("internal_service"),
    B2B_PARTNER("b2b_partner"),
    READ_ONLY("read_only");

    private final String role;

    UserType(String role) { this.role = role; }

    @NotNull
    public static UserType fromString(String value) {
        for (UserType u : values()) {
            if (u.role.equalsIgnoreCase(value)) return u;
        }
        return ADMIN;
        //throw new IllegalArgumentException("Unknown user type: " + value);
    }
}
