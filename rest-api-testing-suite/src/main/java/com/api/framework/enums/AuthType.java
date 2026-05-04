package com.api.framework.enums;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

/** Authentication mechanisms supported by the framework. */
@Getter
public enum AuthType {
    /** Standard OAuth2 client credentials flow. */
    OAUTH2_CLIENT_CREDENTIALS("oauth2_client_credentials"),
    /** OAuth2 Authorization Code flow (token pre-provisioned in config). */
    OAUTH2_AUTH_CODE("oauth2_auth_code"),
    /** Bearer JWT token. */
    BEARER_JWT("bearer_jwt"),
    /** API Key in header. */
    API_KEY_HEADER("api_key_header"),
    /** API Key in query parameter. */
    API_KEY_QUERY("api_key_query"),
    /** HTTP Basic auth. */
    BASIC("basic"),
    /** HMAC signature-based auth. */
    HMAC("hmac"),
    /** Mutual TLS. */
    MTLS("mtls"),
    /** No authentication (public endpoints). */
    NO_AUTH("no_auth");

    private final String value;

    AuthType(String value) { this.value = value; }

    @NotNull
    public static AuthType fromString(String value) {
        for (AuthType a : values()) {
            if (a.value.equalsIgnoreCase(value)) return a;
        }
        return BEARER_JWT;
        //throw new IllegalArgumentException("Unknown auth type: " + value);
    }
}
