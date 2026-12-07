package io.github.jlassiraed.gdpr.core.key.port.out;

import io.github.jlassiraed.gdpr.core.CryptoException;
import io.github.jlassiraed.gdpr.core.KeyManagementException;
import io.github.jlassiraed.gdpr.core.key.domain.SubjectErasedException;
import io.github.jlassiraed.gdpr.core.subject.domain.SubjectId;

/**
 * Encrypts and decrypts data with a key dedicated to one person.
 *
 * <p>This port hides where encryption happens: locally with envelope encryption, or delegated
 * to an external system that never releases its keys.
 */
public interface SubjectCipher {

    /**
     * Creates the key of the subject on first use.
     *
     * @throws SubjectErasedException if the subject was erased
     * @throws CryptoException if the encryption fails
     * @throws KeyManagementException if the key is unavailable
     */
    byte[] encrypt(byte[] plaintext, SubjectId subjectId);

    /**
     * @throws SubjectErasedException if the subject was erased
     * @throws CryptoException if the data cannot be decrypted with the key of this subject
     * @throws KeyManagementException if the key is unavailable
     */
    byte[] decrypt(byte[] encrypted, SubjectId subjectId);

    /**
     * Destroys the key of the subject and forbids creating a new one. Calling it again has no effect.
     *
     * @throws KeyManagementException if the destruction cannot be guaranteed
     */
    void destroyKey(SubjectId subjectId);
}
