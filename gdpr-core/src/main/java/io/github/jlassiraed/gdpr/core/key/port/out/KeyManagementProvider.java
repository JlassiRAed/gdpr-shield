package io.github.jlassiraed.gdpr.core.key.port.out;

import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.ProviderCapability;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import java.util.Set;

/** Protects data keys with a key encryption key that never leaves the provider. */
public interface KeyManagementProvider {

    /** @throws KeyManagementException if the key cannot be wrapped */
    WrappedKey wrap(DataKey key);

    /** @throws KeyManagementException if the key was altered or the provider is unavailable */
    DataKey unwrap(WrappedKey wrappedKey);

    /**
     * Protects the same data key with the current version of the key encryption key, so that the
     * data itself does not have to be encrypted again.
     *
     * @throws KeyManagementException if the key cannot be unwrapped or wrapped
     */
    default WrappedKey rewrap(WrappedKey wrappedKey) {
        return wrap(unwrap(wrappedKey));
    }

    /** Drops anything held in memory about this key, once it is no longer meant to be used. */
    default void evict(WrappedKey wrappedKey) {}

    /** Reported to operators; the library does not change its behaviour on it. */
    default Set<ProviderCapability> capabilities() {
        return Set.of(ProviderCapability.WRAPPING);
    }
}
