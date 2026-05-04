package com.api.framework.auth;

import com.api.framework.enums.AuthType;
import org.jetbrains.annotations.NotNull;

/**
 * Factory that maps an {@link AuthType} to its {@link AuthStrategy}.
 */
public final class AuthStrategyFactory {

    private AuthStrategyFactory() {}

    @NotNull
    public static AuthStrategy get(@NotNull AuthType authType) {
        return switch (authType) {
            case NO_AUTH                   -> new AuthStrategies.NoAuthStrategy();
            case BASIC                     -> new AuthStrategies.BasicAuthStrategy();
            case BEARER_JWT                -> new AuthStrategies.BearerJwtStrategy();
            case OAUTH2_CLIENT_CREDENTIALS -> new AuthStrategies.OAuth2ClientCredentialsStrategy();
            case OAUTH2_AUTH_CODE          -> new AuthStrategies.OAuth2AuthCodeStrategy();
            case API_KEY_HEADER            -> new AuthStrategies.ApiKeyHeaderStrategy();
            case API_KEY_QUERY             -> new AuthStrategies.ApiKeyQueryStrategy();
            case HMAC                      -> new AuthStrategies.HmacStrategy();
            case MTLS                      -> throw new UnsupportedOperationException(
                    "mTLS requires SSL context configuration – configure via RequestSpecBuilder.");
        };
    }
}
