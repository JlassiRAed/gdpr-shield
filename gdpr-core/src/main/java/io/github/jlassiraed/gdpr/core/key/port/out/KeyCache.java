package io.github.jlassiraed.gdpr.core.key.port.out;

import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;

/**
 * Keeps unwrapped data keys in memory. Told when a key is no longer meant to be used, so that its
 * clear form leaves memory without waiting for its expiry.
 */
@FunctionalInterface
public interface KeyCache {

    /** For a provider used without a cache. */
    KeyCache NONE = wrappedKey -> {};

    void evict(WrappedKey wrappedKey);
}
