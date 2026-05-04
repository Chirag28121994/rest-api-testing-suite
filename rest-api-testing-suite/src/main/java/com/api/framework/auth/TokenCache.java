package com.api.framework.auth;

import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe in-memory token cache.
 * Tokens are keyed by a composite of (env, region, userType, authType)
 * and invalidated {@code bufferSeconds} before their stated expiry
 * to avoid clock-skew issues.
 */
@Slf4j
public final class TokenCache {

    private static final TokenCache INSTANCE = new TokenCache();

    private final ConcurrentHashMap<String, CachedToken> store = new ConcurrentHashMap<>();

    private TokenCache() {}

    public static TokenCache getInstance() { return INSTANCE; }

    // ─── Public API ──────────────────────────────────────────────────────────

    public void put(String key, String token, long expiresInSeconds, int bufferSeconds) {
        Instant expiry = Instant.now().plusSeconds(expiresInSeconds - bufferSeconds);
        store.put(key, new CachedToken(token, expiry));
        log.debug("Cached token for key '{}', expires at {}", key, expiry);
    }

    @Nullable
    public String get(String key) {
        CachedToken ct = store.get(key);
        if (ct == null) return null;
        if (ct.isExpired()) {
            log.info("Token expired for key '{}', evicting.", key);
            store.remove(key);
            return null;
        }
        return ct.token();
    }

    public void evict(String key) { store.remove(key); }

    public void evictAll() { store.clear(); }

    // ─── Record ───────────────────────────────────────────────────────────────

    private record CachedToken(String token, Instant expiry) {
        boolean isExpired() { return Instant.now().isAfter(expiry); }
    }
}
