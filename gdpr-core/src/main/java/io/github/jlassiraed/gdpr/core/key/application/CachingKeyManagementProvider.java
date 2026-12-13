package io.github.jlassiraed.gdpr.core.key.application;

import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.ProviderCapability;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyCache;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Keeps unwrapped data keys in memory for a limited time, to spare calls to the provider. At most
 * {@code maximumSize} keys are held, the least recently used being dropped first.
 *
 * <p>It does not delay erasure, even across instances: the subject key repository is still read on
 * every operation, so the cached key of an erased subject can no longer be reached. {@link #evict}
 * only removes it from memory sooner: give this object to the cipher as its {@link KeyCache} too.
 */
public final class CachingKeyManagementProvider implements KeyManagementProvider, KeyCache {

    private record CachedKey(DataKey key, Instant expiry) {}

    private final KeyManagementProvider delegate;
    private final Duration timeToLive;
    private final Clock clock;
    private final Map<WrappedKey, CachedKey> cache;

    public CachingKeyManagementProvider(KeyManagementProvider delegate, Duration timeToLive, int maximumSize) {
        this(delegate, timeToLive, maximumSize, Clock.systemUTC());
    }

    CachingKeyManagementProvider(
            KeyManagementProvider delegate, Duration timeToLive, int maximumSize, Clock clock) {
        if (timeToLive.isNegative() || timeToLive.isZero() || maximumSize < 1) {
            throw new IllegalArgumentException("The cache needs a positive duration and size");
        }
        this.delegate = Objects.requireNonNull(delegate);
        this.timeToLive = timeToLive;
        this.clock = clock;
        this.cache = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<WrappedKey, CachedKey> eldest) {
                return size() > maximumSize;
            }
        };
    }

    @Override
    public WrappedKey wrap(DataKey key) {
        return delegate.wrap(key);
    }

    @Override
    public DataKey unwrap(WrappedKey wrappedKey) {
        CachedKey cached = lookup(wrappedKey);
        if (cached != null && clock.instant().isBefore(cached.expiry())) {
            return cached.key();
        }
        // Outside the lock: a slow provider must not block the readers of other keys.
        DataKey key = delegate.unwrap(wrappedKey);
        store(wrappedKey, new CachedKey(key, clock.instant().plus(timeToLive)));
        return key;
    }

    @Override
    public WrappedKey rewrap(WrappedKey wrappedKey) {
        return delegate.rewrap(wrappedKey);
    }

    @Override
    public synchronized void evict(WrappedKey wrappedKey) {
        cache.remove(wrappedKey);
    }

    @Override
    public Set<ProviderCapability> capabilities() {
        return delegate.capabilities();
    }

    private synchronized CachedKey lookup(WrappedKey wrappedKey) {
        return cache.get(wrappedKey);
    }

    private synchronized void store(WrappedKey wrappedKey, CachedKey entry) {
        cache.put(wrappedKey, entry);
    }
}
