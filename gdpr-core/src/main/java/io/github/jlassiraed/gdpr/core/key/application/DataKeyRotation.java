package io.github.jlassiraed.gdpr.core.key.application;

import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.KeyRing;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.CipherEngine;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyCache;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import io.github.jlassiraed.gdpr.core.key.port.out.RotatableKeyRepository;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.Objects;
import java.util.Optional;

/**
 * Renews the data key of one subject, in three steps:
 *
 * <ol>
 *   <li>{@link #renew}: new values are encrypted with a new key, old ones stay readable;
 *   <li>the application encrypts all the data of the subject again, by revealing, protecting and
 *       saving every object. The library cannot do it: it does not know where the data is;
 *   <li>{@link #retirePrevious}: the old key is destroyed. Any value not encrypted again, including
 *       one written by a process that still held the old key, is then lost.
 * </ol>
 *
 * <p>For envelope encryption only: in delegated mode the external system renews its own keys.
 * Fingerprints of searchable fields do not depend on this key.
 */
public final class DataKeyRotation {

    private final CipherEngine engine;
    private final KeyManagementProvider keyProvider;
    private final RotatableKeyRepository keys;
    private final KeyCache keyCache;

    /** For a provider used without a cache. */
    public DataKeyRotation(CipherEngine engine, KeyManagementProvider keyProvider, RotatableKeyRepository keys) {
        this(engine, keyProvider, keys, KeyCache.NONE);
    }

    /** @param keyCache told to drop the retired key, usually the caching provider itself */
    public DataKeyRotation(
            CipherEngine engine, KeyManagementProvider keyProvider, RotatableKeyRepository keys, KeyCache keyCache) {
        this.engine = Objects.requireNonNull(engine);
        this.keyProvider = Objects.requireNonNull(keyProvider);
        this.keys = Objects.requireNonNull(keys);
        this.keyCache = Objects.requireNonNull(keyCache);
    }

    /**
     * @throws KeyManagementException if the subject has no key, if a renewal is already in progress,
     *     or if the key changed meanwhile
     * @throws io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException if the subject was erased
     */
    public void renew(SubjectId subjectId) {
        WrappedKey stored = storedKey(subjectId);
        KeyRing ring = KeyRing.read(stored);
        // A second renewal would drop a key that some data may still need.
        if (ring.previous().isPresent()) {
            throw new KeyManagementException("A renewal is already in progress for this data subject", null);
        }
        KeyRing renewed = new KeyRing(keyProvider.wrap(engine.generateKey()), Optional.of(ring.current()));
        replace(subjectId, stored, renewed);
    }

    /**
     * Ends a renewal. Calling it when none is in progress has no effect.
     *
     * @throws KeyManagementException if the subject has no key or the key changed meanwhile
     */
    public void retirePrevious(SubjectId subjectId) {
        WrappedKey stored = storedKey(subjectId);
        KeyRing ring = KeyRing.read(stored);
        if (ring.previous().isEmpty()) {
            return;
        }
        replace(subjectId, stored, new KeyRing(ring.current(), Optional.empty()));
        keyCache.evict(ring.previous().get());
    }

    private WrappedKey storedKey(SubjectId subjectId) {
        return keys.find(subjectId)
                .orElseThrow(() -> new KeyManagementException("No key exists for this data subject", null));
    }

    private void replace(SubjectId subjectId, WrappedKey expected, KeyRing replacement) {
        if (!keys.replace(subjectId, expected, replacement.stored())) {
            throw new KeyManagementException("The key of this data subject changed meanwhile", null);
        }
    }
}
