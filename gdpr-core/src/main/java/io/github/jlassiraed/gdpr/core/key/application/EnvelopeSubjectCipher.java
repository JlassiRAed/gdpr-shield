package io.github.jlassiraed.gdpr.core.key.application;

import io.github.jlassiraed.gdpr.core.CryptoException;
import io.github.jlassiraed.gdpr.core.key.domain.KeyRing;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.CipherEngine;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyCache;
import io.github.jlassiraed.gdpr.core.key.port.out.KeyManagementProvider;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectCipher;
import io.github.jlassiraed.gdpr.core.key.port.out.SubjectKeyRepository;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;
import java.util.Objects;
import java.util.Optional;

/**
 * Envelope encryption: each subject has a data key that encrypts locally, and that is only stored
 * wrapped by the provider.
 */
public final class EnvelopeSubjectCipher implements SubjectCipher {

    private final CipherEngine engine;
    private final KeyManagementProvider keyProvider;
    private final SubjectKeyRepository keys;
    private final KeyCache keyCache;

    /** For a provider used without a cache. */
    public EnvelopeSubjectCipher(
            CipherEngine engine, KeyManagementProvider keyProvider, SubjectKeyRepository keys) {
        this(engine, keyProvider, keys, KeyCache.NONE);
    }

    /** @param keyCache told to drop the keys of an erased subject, usually the caching provider itself */
    public EnvelopeSubjectCipher(
            CipherEngine engine, KeyManagementProvider keyProvider, SubjectKeyRepository keys, KeyCache keyCache) {
        this.engine = Objects.requireNonNull(engine);
        this.keyProvider = Objects.requireNonNull(keyProvider);
        this.keys = Objects.requireNonNull(keys);
        this.keyCache = Objects.requireNonNull(keyCache);
    }

    @Override
    public byte[] encrypt(byte[] plaintext, SubjectId subjectId) {
        WrappedKey stored = keys.find(subjectId).orElseGet(() -> createKey(subjectId));
        return engine.encrypt(plaintext, keyProvider.unwrap(KeyRing.read(stored).current()));
    }

    @Override
    public byte[] decrypt(byte[] encrypted, SubjectId subjectId) {
        // Never create a key here: it could not decrypt anything.
        KeyRing ring = keys.find(subjectId)
                .map(KeyRing::read)
                .orElseThrow(() -> new CryptoException("No key exists for this data subject"));
        try {
            return engine.decrypt(encrypted, keyProvider.unwrap(ring.current()));
        } catch (CryptoException notEncryptedWithTheCurrentKey) {
            if (ring.previous().isEmpty()) {
                throw notEncryptedWithTheCurrentKey;
            }
            return engine.decrypt(encrypted, keyProvider.unwrap(ring.previous().get()));
        }
    }

    @Override
    public void destroyKey(SubjectId subjectId) {
        Optional<WrappedKey> destroyed = storedKey(subjectId);
        keys.destroy(subjectId);
        destroyed.map(KeyRing::read)
                .ifPresent(ring -> ring.keys().forEach(keyCache::evict));
    }

    private Optional<WrappedKey> storedKey(SubjectId subjectId) {
        try {
            return keys.find(subjectId);
        } catch (SubjectErasedException alreadyErased) {
            return Optional.empty();
        }
    }

    private WrappedKey createKey(SubjectId subjectId) {
        // saveIfAbsent returns the winning key when another thread created one first.
        return keys.saveIfAbsent(subjectId, keyProvider.wrap(engine.generateKey()));
    }
}
