package io.github.jlassiraed.gdpr.core.key.port.out;

import io.github.jlassiraed.gdpr.core.CryptoException;
import io.github.jlassiraed.gdpr.core.key.domain.DataKey;

/** Authenticated encryption performed locally. */
public interface CipherEngine {

    /** Returns a new random key suited to this engine. */
    DataKey generateKey();

    /**
     * Encrypts with a fresh nonce. The result carries everything needed to decrypt it, except the key.
     *
     * @throws CryptoException if the encryption fails
     */
    byte[] encrypt(byte[] plaintext, DataKey key);

    /**
     * @throws CryptoException if the key is wrong, or the data is unreadable or was altered
     */
    byte[] decrypt(byte[] encrypted, DataKey key);
}
