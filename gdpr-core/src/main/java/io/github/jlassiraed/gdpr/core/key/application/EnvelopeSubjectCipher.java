package io.github.jlassiraed.gdpr.core.key.application;

import io.github.jlassiraed.gdpr.core.CryptoException;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.key.domain.WrappedKey;
import io.github.jlassiraed.gdpr.core.key.port.out.CipherEngine;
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

    public EnvelopeSubjectCipher(
            CipherEngine engine, KeyManagementProvider keyProvider, SubjectKeyRepository keys) {
        this.engine = Objects.requireNonNull(engine);
        this.keyProvider = Objects.requireNonNull(keyProvider);
        this.keys = Objects.requireNonNull(keys);
    }

    @Override
    public byte[] encrypt(byte[] plaintext, SubjectId subjectId) {
        WrappedKey wrappedKey = keys.find(subjectId).orElseGet(() -> createKey(subjectId));
        return engine.encrypt(plaintext, keyProvider.unwrap(wrappedKey));
    }

    @Override
    public byte[] decrypt(byte[] encrypted, SubjectId subjectId) {
        // Never create a key here: it could not decrypt anything.
        DataKey key = keys.find(subjectId)
                .map(keyProvider::unwrap)
                .orElseThrow(() -> new CryptoException("No key exists for this data subject"));
        return engine.decrypt(encrypted, key);
    }

    @Override
    public void destroyKey(SubjectId subjectId) {
        Optional<WrappedKey> destroyed = storedKey(subjectId);
        keys.destroy(subjectId);
        destroyed.ifPresent(keyProvider::evict);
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
